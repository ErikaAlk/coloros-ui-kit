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
  const bar = floatingBar ? CoTokens.floatingNavBar.height + CoTokens.floatingNavBar.toNavBar + T.marginH : 0;
  const base = coarse ? Math.max(T.marginH, bar) : CoTokens.desktop.toastBottom;
  const bottom = keyboard > 0 ? `${keyboard + T.keyboardGap}px` : `calc(${base}px + env(safe-area-inset-bottom, 0px))`;
  return (
    <Sonner
      theme={theme}
      position="bottom-center"
      visibleToasts={T.visible}
      gap={T.gap}
      duration={N.duration}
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

type Options = Pick<ExternalToast, 'id' | 'description' | 'duration' | 'onDismiss' | 'onAutoClose'> & { action?: { label: string; onClick: () => void } };

const timed = (options?: Options, fallback: number = N.duration): ExternalToast => ({ duration: options?.action ? T.durationAction : fallback, ...options });

/** 进行中至少显示 loadingMin，避免闪一下就换状态。 */
async function atLeast<T>(work: Promise<T>, ms: number): Promise<T> {
  await Promise.allSettled([work, new Promise((done) => setTimeout(done, ms))]);
  return work;
}

export const toast = {
  show: (message: string, options?: Options) => sonner(message, timed(options)),
  success: (message: string, options?: Options) => sonner.success(message, timed(options)),
  error: (message: string, options?: Options) => sonner.error(message, timed(options, T.durationError)),
  loading: (message: string, options?: Options) => sonner.loading(message, { ...options, duration: Number.POSITIVE_INFINITY }),
  dismiss: (id?: string | number) => sonner.dismiss(id),
  /** 进行中到成功或失败：同一条原位切换。 */
  promise: <T,>(work: Promise<T>, text: { loading: string; success: string | ((value: T) => string); error: string | ((error: unknown) => string) }) =>
    sonner.promise(atLeast(work, CoTokens.toast.loadingMin), text),
};
