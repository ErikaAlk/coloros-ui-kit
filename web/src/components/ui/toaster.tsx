import { Check, CircleAlert, X } from 'lucide-react';
import { Toaster as Sonner, toast as sonner, type ExternalToast } from 'sonner';
import { useEffect, useState } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { useMediaQuery } from '@/lib/motion';
import { Icon } from './icon';
import { Spinner } from './progress';

const T = CoTokens.toast;
const N = CoTokens.snackBar;

/** 虚拟键盘占用的高度。 */
function useKeyboardInset(): number {
  const [inset, setInset] = useState(0);
  useEffect(() => {
    const viewport = window.visualViewport;
    if (!viewport) return;
    const update = () => setInset(Math.max(0, window.innerHeight - viewport.height - viewport.offsetTop));
    viewport.addEventListener('resize', update);
    viewport.addEventListener('scroll', update);
    return () => {
      viewport.removeEventListener('resize', update);
      viewport.removeEventListener('scroll', update);
    };
  }, []);
  return inset;
}

export type ToasterProps = {
  /** 页面底部有悬浮底栏时避开它。 */
  floatingBar?: boolean;
  theme?: 'light' | 'dark' | 'system';
};

/** 轻提示容器：整个应用只挂一个。触控在底部居中、可下滑或左右滑关闭；键鼠在底部居中，距底 24。 */
export function Toaster({ floatingBar = false, theme = 'system' }: ToasterProps) {
  const coarse = useMediaQuery('(pointer: coarse)');
  const keyboard = useKeyboardInset();
  // 按住提示时暂停计时（滑动关闭途中不会到时消失），每个指针分开记；记录能悬停的指针（鼠标、触控笔）的位置，触摸不算悬停
  useEffect(() => {
    const move = (event: PointerEvent) => {
      if (event.pointerType !== 'touch') hover = { x: event.clientX, y: event.clientY };
    };
    const down = (event: PointerEvent) => {
      if (event.target instanceof Element && event.target.closest('[data-sonner-toaster]') !== null) pressed.add(event.pointerId);
      move(event);
    };
    const up = (event: PointerEvent) => {
      pressed.delete(event.pointerId);
    };
    const leave = (event: PointerEvent) => {
      // 离开窗口，或触控笔离开感应范围
      if (event.pointerType !== 'touch' && event.relatedTarget === null) hover = null;
    };
    document.addEventListener('pointerdown', down, true);
    document.addEventListener('pointerup', up, true);
    document.addEventListener('pointercancel', up, true);
    document.addEventListener('pointerover', move, true);
    document.addEventListener('pointermove', move, true);
    document.addEventListener('pointerout', leave, true);
    return () => {
      // 卸载后收不到抬起事件，按住和悬停的记录一并清掉，重新挂载时从头记录
      pressed.clear();
      hover = null;
      document.removeEventListener('pointerdown', down, true);
      document.removeEventListener('pointerup', up, true);
      document.removeEventListener('pointercancel', up, true);
      document.removeEventListener('pointerover', move, true);
      document.removeEventListener('pointermove', move, true);
      document.removeEventListener('pointerout', leave, true);
    };
  }, []);
  const bar = floatingBar ? CoTokens.floatingNavBar.height + CoTokens.floatingNavBar.toNavBar + T.marginH : 0;
  const base = coarse ? Math.max(T.marginH, bar) : CoTokens.desktop.toastBottom;
  const bottom = keyboard > 0 ? `${keyboard + T.keyboardGap}px` : `calc(${base}px + env(safe-area-inset-bottom, 0px))`;
  return (
    <Sonner
      theme={theme}
      position="bottom-center"
      visibleToasts={T.visible}
      gap={T.gap}
      duration={Number.POSITIVE_INFINITY}
      offset={{ bottom }}
      mobileOffset={{ bottom, left: T.marginH, right: T.marginH }}
      swipeDirections={['bottom', 'left', 'right']}
      containerAriaLabel="通知"
      icons={{
        success: <Icon as={Check} size="menu" strokeWidth={T.iconStroke} className="text-success" />,
        error: <Icon as={CircleAlert} size="menu" strokeWidth={T.iconStroke} className="text-error" />,
        loading: <Spinner />,
        close: <Icon as={X} size="mini" />,
      }}
      toastOptions={{
        unstyled: true,
        closeButtonAriaLabel: '关闭',
        classNames: {
          toast:
            'mx-auto flex w-fit select-none min-w-40 max-w-full items-center gap-(--co-toast-icon-gap) rounded-[22px] bg-[var(--co-snack-bar-bg)] px-(--co-snack-bar-padding-h) py-(--co-snack-bar-padding-v) text-label1 shadow-floating !left-0 !right-0',
          content: 'min-w-0 flex-1',
          title: 'text-[length:var(--co-snack-bar-text-size)] leading-5 font-medium wrap-anywhere',
          description: 'mt-(--co-toast-description-gap) text-d-meta text-label2',
          icon: 'grid size-(--co-toast-icon) shrink-0 place-items-center',
          actionButton: 'ml-2 max-w-(--co-snack-bar-action-max-width) shrink-0 truncate rounded-full text-[length:var(--co-snack-bar-text-size)] font-medium text-primary-text',
          closeButton: 'order-last grid size-6 shrink-0 place-items-center rounded-full text-label2',
        },
      }}
    />
  );
}

type Id = string | number;
type Options = Pick<ExternalToast, 'id' | 'description' | 'duration' | 'onDismiss' | 'onAutoClose'> & { action?: { label: string; onClick: () => void } };

/**
 * 停留时间由这里计算（spec 12 §3）：只有页面上实际显示在前 visible 条里的提示在走（按 Sonner 渲染出的 data-visible 判断，
 * 同一帧里按堆叠顺序处理），被挤到后面的等补位后才开始；指针悬停、堆叠展开（点按、键盘聚焦）、按住或页面在后台时暂停。
 * Sonner 里一律设为不自动关闭。
 *
 * 每条打开着的提示对应一项：id 是调用方使用的公开 id，key 是交给 Sonner 的内部 id，同时用作卡片的类名。
 * 同一公开 id 在提示打开期间原位更新（进行中换成成功或失败）；关闭后再用它打开时换一个新的 key，作为新的一条出现在最前面，
 * 旧卡片的退场与卸载只影响旧的一项。key 由计数生成，和公开 id 的类型、内容无关。
 */
type Entry = {
  id: Id;
  key: string;
  left: number | null;
  onAutoClose?: ExternalToast['onAutoClose'];
  /** 已通过操作按钮关闭。 */
  acted?: boolean;
};
/** 打开着的提示，到时、关闭或点操作按钮后移出。 */
const queue: Entry[] = [];
/** 在提示上按下、还没抬起或取消的指针。 */
const pressed = new Set<number>();
/** 鼠标或触控笔最后的位置（视口坐标）；离开窗口后为 null。 */
let hover: { x: number; y: number } | null = null;
let frame = 0;
let last = 0;
/** 调用方没给 id 时生成公开 id 的计数。 */
let counter = 0;
/** 生成内部 key 的计数。 */
let cards = 0;

/**
 * 悬停按鼠标或触控笔的坐标逐帧命中判断：Sonner 用同一 id 更新内容（进行中换成成功或失败）时会把 data-expanded 置回 false，
 * 触摸后浏览器会改动 :hover，两者都和指针实际停在哪里无关。提示移位或增删时，下一帧按新的位置判断。
 */
function hovered(): boolean {
  return hover !== null && document.elementFromPoint(hover.x, hover.y)?.closest('[data-sonner-toaster]') != null;
}

function paused(): boolean {
  return pressed.size > 0 || document.visibilityState !== 'visible' || hovered() || document.querySelector('[data-sonner-toast][data-expanded="true"]') !== null;
}

/** 正在显示的提示，按 Sonner 的渲染顺序排列（最前面的一条在先）：卡片已渲染、在堆叠的前 visible 条里，并且不在退场途中。 */
function shown(): Entry[] {
  const visible = document.querySelectorAll('[data-sonner-toast][data-visible="true"]:not([data-removed="true"])');
  return [...visible].flatMap((card) => queue.filter((entry) => card.classList.contains(entry.key)));
}

function tick(now: number) {
  // 页面在后台时浏览器停发帧，回来后的第一帧不把这段空档算进去
  const elapsed = last ? Math.min(now - last, CoTokens.motion.duration.veryFast) : 0;
  last = now;
  // 自动关闭回调抛出的异常照常上报；finally 保证后续提示继续计时，没处理完的提示下一帧接着处理
  try {
    if (!paused()) {
      for (const entry of shown()) {
        // 同一帧里前面提示的回调可能已关闭这一条，或用相同 id 重新打开（队列里换成了新的一项），这一项就不再计时
        if (entry.left === null || !queue.includes(entry)) continue;
        entry.left -= elapsed;
        if (entry.left <= 0) {
          entry.left = null;
          forget(entry);
          sonner.dismiss(entry.key);
          entry.onAutoClose?.({ id: entry.id });
        }
      }
    }
  } finally {
    frame = queue.some((entry) => entry.left !== null) ? requestAnimationFrame(tick) : 0;
    if (!frame) last = 0;
  }
}

/** 按项移除：旧卡片的关闭回调晚于同 id 重新打开时，不会把新的一项移走。 */
function forget(entry: Entry) {
  const at = queue.indexOf(entry);
  if (at >= 0) queue.splice(at, 1);
}

function settle(entry: Entry, options?: Options): ExternalToast {
  const { duration: _duration, onAutoClose: _autoClose, onDismiss, action, ...rest } = options ?? {};
  return {
    ...rest,
    id: entry.key,
    className: entry.key,
    duration: Number.POSITIVE_INFINITY,
    // 先关掉这一条再执行调用方的操作：操作里卸载容器或抛出异常时，卡片和计时项都已移除，不会留下关不掉的旧提示。
    // Sonner 点操作按钮关闭时不调 onDismiss，这里保持一致
    action: action && {
      label: action.label,
      onClick: () => {
        entry.acted = true;
        forget(entry);
        sonner.dismiss(entry.key);
        action.onClick();
      },
    },
    onDismiss: (t) => {
      forget(entry);
      if (!entry.acted) onDismiss?.({ ...t, id: entry.id });
    },
  };
}

/** 调用方没给 id 时生成一个，跳过正在使用的公开 id。 */
function fresh(): Id {
  let id: Id;
  do id = `co-toast-${++counter}`;
  while (queue.some((e) => e.id === id));
  return id;
}

/**
 * 把内容交给 Sonner 显示在 entry 对应的卡片上，停留时间从这次显示算起。
 * 显示成功后才写入计时队列，显示出错时队列里不留下这一项。
 */
function present(show: (message: string, data: ExternalToast) => Id, message: string, entry: Entry, options: Options | undefined, left: number | null) {
  show(message, settle(entry, options));
  entry.left = left;
  entry.onAutoClose = options?.onAutoClose ?? entry.onAutoClose;
  if (!queue.includes(entry)) queue.push(entry);
  if (left !== null && !frame) frame = requestAnimationFrame(tick);
}

/** 同一公开 id 的提示还打开着时原位更新，否则新建一项。 */
function open(show: (message: string, data: ExternalToast) => Id, message: string, options: Options | undefined, fallback: number | null): Entry {
  const id = options?.id ?? fresh();
  const ms = fallback === null ? null : (options?.duration ?? (options?.action ? T.durationAction : fallback));
  const entry = queue.find((e) => e.id === id) ?? { id, key: `co-toast-card-${++cards}`, left: null };
  present(show, message, entry, options, ms !== null && Number.isFinite(ms) ? ms : null);
  return entry;
}

export const toast = {
  show: (message: string, options?: Options) => open(sonner, message, options, N.duration).id,
  success: (message: string, options?: Options) => open(sonner.success, message, options, N.duration).id,
  error: (message: string, options?: Options) => open(sonner.error, message, options, T.durationError).id,
  loading: (message: string, options?: Options) => open(sonner.loading, message, options, null).id,
  dismiss: (id?: Id) => {
    for (const entry of queue.filter((e) => id === undefined || e.id === id)) {
      forget(entry);
      sonner.dismiss(entry.key);
    }
  },
  /**
   * 进行中到成功或失败：同一条原位切换，停留时间从切换时算起；进行中至少显示 loadingMin，避免闪一下就换状态。
   * 结果只更新发起时打开的那一条，它已被关闭（包括之后有新提示用了同一 id）时不再显示结果。
   * 返回值与原操作一致：成功时给出原来的值，失败时交还原来的错误。
   */
  promise: async <R,>(work: Promise<R>, text: { loading: string; success: string | ((value: R) => string); error: string | ((error: unknown) => string) }): Promise<R> => {
    const entry = open(sonner.loading, text.loading, undefined, null);
    const [result] = await Promise.all([Promise.allSettled([work]), new Promise((done) => setTimeout(done, T.loadingMin))]);
    if (queue.includes(entry)) {
      if (result[0].status === 'fulfilled') present(sonner.success, typeof text.success === 'function' ? text.success(result[0].value) : text.success, entry, undefined, N.duration);
      else present(sonner.error, typeof text.error === 'function' ? text.error(result[0].reason) : text.error, entry, undefined, T.durationError);
    }
    return work;
  },
};
