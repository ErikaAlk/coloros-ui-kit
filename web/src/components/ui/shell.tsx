import { Menu as MenuIcon, type LucideIcon } from 'lucide-react';
import { Dialog } from 'radix-ui';
import { AnimatePresence, motion } from 'motion/react';
import { useId, useRef, useState, type KeyboardEvent, type ReactNode } from 'react';
import { coListPaneWidth, useCoWindowClass } from '@/hooks/use-window-class';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { pressScaleHandler, useCoTransition } from '@/lib/motion';
import { cn } from '@/lib/utils';
import { IconButton } from './button';
import { Icon } from './icon';
import { Tooltip } from './popover';

const L = CoTokens.layout;

export type NavItem = { id: string; label: string; icon: LucideIcon; href?: string };

type NavProps = { label: string; items: readonly NavItem[]; current: string; onNavigate: (id: string) => void };

/** 上下方向键在一组导航项之间移动焦点。 */
function roving(event: KeyboardEvent<HTMLElement>, horizontal = false) {
  const keys = horizontal ? ['ArrowLeft', 'ArrowRight'] : ['ArrowUp', 'ArrowDown'];
  const step = event.key === keys[0] ? -1 : event.key === keys[1] ? 1 : 0;
  const edge = event.key === 'Home' ? 0 : event.key === 'End' ? -1 : null;
  if (!step && edge === null) return;
  const items = [...event.currentTarget.querySelectorAll<HTMLElement>('[data-nav-item]')];
  const index = items.indexOf(document.activeElement as HTMLElement);
  event.preventDefault();
  items.at(edge ?? (index + step + items.length) % items.length)?.focus();
}

/** 侧栏（≥ 840）：宽 224，选中项换实心图标、主题色文字、fill8 底。 */
export function Sidebar({ label, items, current, onNavigate, header }: NavProps & { header?: ReactNode }) {
  const id = useId();
  const { spring } = useCoTransition();
  return (
    <nav aria-label={label} data-slot="sidebar" onKeyDown={roving} className="isolate flex h-full w-(--co-adaptive-side-pane-width) shrink-0 flex-col gap-1 overflow-y-auto px-3 py-4">
      {header ? <div className="px-3 pb-3">{header}</div> : null}
      {items.map((item) => (
        <button
          key={item.id}
          type="button"
          data-nav-item
          aria-current={item.id === current ? 'page' : undefined}
          onClick={() => onNavigate(item.id)}
          className={cn(
            'co-state flex h-(--co-desktop-nav-item) shrink-0 cursor-default items-center gap-3 rounded-[var(--co-desktop-nav-item-radius)] px-3 text-left text-pc-row-title',
            item.id === current ? 'text-primary-text' : 'text-label1',
          )}
        >
          {item.id === current ? <motion.span layoutId={id} transition={spring(CoTokens.segment.move)} className="absolute inset-0 -z-20 rounded-[inherit] bg-fill8" /> : null}
          <Icon as={item.icon} size="desktop" filled={item.id === current} />
          <span className="truncate">{item.label}</span>
        </button>
      ))}
    </nav>
  );
}

/** 图标竖栏（600 至 840）：宽 72，悬停显示名称。 */
export function Rail({ label, items, current, onNavigate }: NavProps) {
  return (
    <nav aria-label={label} data-slot="rail" onKeyDown={roving} className="flex h-full w-(--co-adaptive-rail-width) shrink-0 flex-col items-center gap-(--co-adaptive-rail-item-gap) overflow-y-auto pt-(--co-adaptive-rail-top) pb-(--co-adaptive-rail-bottom)">
      {items.map((item) => (
        <Tooltip key={item.id} label={item.label} placement="right">
          <button
            type="button"
            data-nav-item
            aria-label={item.label}
            aria-current={item.id === current ? 'page' : undefined}
            onClick={() => onNavigate(item.id)}
            className={cn('co-state grid size-12 shrink-0 cursor-default place-items-center rounded-m', item.id === current ? 'bg-fill8 text-primary-text' : 'text-label1')}
          >
            <Icon as={item.icon} size="toolbar" filled={item.id === current} />
          </button>
        </Tooltip>
      ))}
    </nav>
  );
}

/** 悬浮底栏（触控且 < 600）：高 56，距底 8，选中换实心图标。 */
export function FloatingNavBar({ label, items, current, onNavigate }: NavProps) {
  return (
    <div className="pointer-events-none fixed inset-x-0 bottom-0 z-40 flex justify-center px-4 pb-[calc(var(--co-floating-nav-bar-to-nav-bar)+env(safe-area-inset-bottom,0px))]">
      <nav
        aria-label={label}
        data-slot="floating-nav-bar"
        onKeyDown={(event) => roving(event, true)}
        onPointerDown={pressScaleHandler}
        className="co-float pointer-events-auto flex h-(--co-floating-nav-bar-height) items-center gap-(--co-floating-nav-bar-item-spacing) rounded-full px-(--co-floating-nav-bar-padding)"
      >
        {items.map((item) => (
          <button
            key={item.id}
            type="button"
            data-nav-item
            aria-current={item.id === current ? 'page' : undefined}
            onClick={() => onNavigate(item.id)}
            className="flex h-(--co-floating-nav-bar-item-height) w-(--co-floating-nav-bar-item-max-width) cursor-default flex-col items-center justify-center gap-(--co-floating-nav-bar-title-gap) rounded-full text-label1 active:opacity-60"
          >
            <Icon as={item.icon} size="toolbar" filled={item.id === current} />
            <span className="max-w-full truncate text-[10px] leading-[14px] font-medium">{item.label}</span>
          </button>
        ))}
      </nav>
    </div>
  );
}

export type AppShellProps = NavProps & { title: string; header?: ReactNode; children: ReactNode };

/** 应用骨架：按窗口宽度换一级导航。紧凑窗口在触控下用悬浮底栏，在键鼠下用左侧抽屉。 */
export function AppShell({ label, items, current, onNavigate, title, header, children }: AppShellProps) {
  const { windowClass } = useCoWindowClass();
  const [open, setOpen] = useState(false);
  const { curve } = useCoTransition();
  const move = curve(CoTokens.motion.easing.move, CoTokens.motion.duration.normal);
  const nav = { label, items, current, onNavigate };
  return (
    <div data-slot="app-shell" data-window-class={windowClass} className="flex h-dvh w-full overflow-hidden bg-bg-grouped text-label1">
      <a href="#co-main" className="sr-only z-60 rounded-full bg-surface-top px-4 py-2 focus-visible:not-sr-only focus-visible:absolute focus-visible:top-2 focus-visible:left-2">
        跳到内容
      </a>
      {windowClass === 'expanded' || windowClass === 'wide' ? <Sidebar {...nav} header={header ?? <span className="text-pc-section-title">{title}</span>} /> : null}
      {windowClass === 'medium' ? <Rail {...nav} /> : null}
      {windowClass === 'compact' ? (
        <>
          <div className="pointer-coarse:hidden">
            <Dialog.Root open={open} onOpenChange={setOpen}>
              <Dialog.Trigger asChild>
                <IconButton label="打开导航" className="absolute top-2.5 left-2 z-30">
                  <Icon as={MenuIcon} />
                </IconButton>
              </Dialog.Trigger>
              <AnimatePresence>
                {open ? (
                  <Dialog.Portal forceMount>
                    <Dialog.Overlay asChild forceMount>
                      <motion.div className="fixed inset-0 z-50 bg-scrim" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={move} />
                    </Dialog.Overlay>
                    <Dialog.Content asChild forceMount aria-describedby={undefined}>
                      <motion.div className="fixed inset-y-0 left-0 z-50 w-(--co-layout-drawer) max-w-[85vw] bg-bg-grouped *:w-full" initial={{ x: '-100%' }} animate={{ x: 0 }} exit={{ x: '-100%' }} transition={move}>
                        <Sidebar
                          {...nav}
                          header={<Dialog.Title className="text-pc-section-title">{title}</Dialog.Title>}
                          onNavigate={(next) => {
                            setOpen(false);
                            onNavigate(next);
                          }}
                        />
                      </motion.div>
                    </Dialog.Content>
                  </Dialog.Portal>
                ) : null}
              </AnimatePresence>
            </Dialog.Root>
          </div>
          <div className="pointer-fine:hidden">
            <FloatingNavBar {...nav} />
          </div>
        </>
      ) : null}
      <main id="co-main" tabIndex={-1} className="min-w-0 flex-1 outline-none">
        {children}
      </main>
    </div>
  );
}

export type PageProps = {
  title: string;
  status?: ReactNode;
  actions?: ReactNode;
  /** content：设置与详情，居中最宽 720；reading：长文，最宽 640；workspace：表格与看板，最宽 1440。 */
  width?: 'content' | 'reading' | 'workspace';
  /** 右侧属性区，宽屏才常驻。 */
  inspector?: ReactNode;
  children: ReactNode;
};

/** 页面：标题固定在内容顶部并与内容列左缘对齐，内容从渐变模糊的顶栏下面滚过。 */
export function Page({ title, status, actions, width = 'content', inspector, children }: PageProps) {
  const header = useRef<HTMLElement>(null);
  const { windowClass } = useCoWindowClass();
  const column = cn('mx-auto w-full', width === 'content' ? 'max-w-content' : width === 'reading' ? 'max-w-reading' : 'max-w-workspace');
  return (
    <div className="flex h-full min-w-0">
      <div
        data-slot="page"
        tabIndex={-1}
        className="min-w-0 flex-1 overflow-x-clip overflow-y-auto overscroll-contain outline-none"
        onScroll={(event) => header.current?.style.setProperty('--co-top-progress', String(Math.min(1, event.currentTarget.scrollTop / CoTokens.topBar.blurDistance)))}
      >
        <header ref={header} className="co-top-blur sticky top-0 z-20 px-(--co-page-margin) pt-[env(safe-area-inset-top,0px)]">
          <div className={cn(column, 'flex min-h-(--co-top-bar-height) items-center gap-2 py-2', windowClass === 'compact' && 'pointer-fine:pl-10')}>
            <div className="min-w-0 flex-1">
              <h1 tabIndex={-1} className="truncate text-d-page-title outline-none">
                {title}
              </h1>
              {status ? <p className="truncate text-pc-body text-label2">{status}</p> : null}
            </div>
            {actions ? <div className="flex shrink-0 items-center gap-2">{actions}</div> : null}
          </div>
        </header>
        <div className={cn('px-(--co-page-margin) pt-2 pb-10', windowClass === 'compact' && 'pointer-coarse:pb-[calc(var(--co-floating-nav-bar-height)+var(--co-floating-nav-bar-to-nav-bar)+env(safe-area-inset-bottom,0px)+32px)]')}>
          <div className={column}>{children}</div>
        </div>
      </div>
      {inspector && windowClass === 'wide' ? (
        <aside data-slot="inspector" className="w-(--co-layout-inspector) shrink-0 overflow-y-auto px-4 py-4">
          {inspector}
        </aside>
      ) : null}
    </div>
  );
}

export type ListDetailProps = { list: (expanded: boolean) => ReactNode; detail: ReactNode; showDetail: boolean; placeholder: string; label: string };

/** 列表-详情：容器宽 ≥ 600 双栏，主栏 clamp(0.4 × 总宽, 280, 412)、可拖动或用方向键调宽；窄于 600 只显示一栏。 */
export function ListDetail({ list, detail, showDetail, placeholder, label }: ListDetailProps) {
  const box = useRef<HTMLDivElement>(null);
  const { width } = useCoWindowClass(box);
  const [custom, setCustom] = useState<number>();
  const expanded = width >= L.medium;
  const A = CoTokens.adaptive;
  const limit = (value: number) => Math.min(A.listMax, Math.max(A.listMin, value));
  const pane = custom ?? coListPaneWidth(width);
  if (!expanded) {
    return (
      <div ref={box} data-slot="list-detail" data-expanded={false} className="h-full w-full overflow-y-auto">
        {showDetail ? detail : list(false)}
      </div>
    );
  }
  return (
    <div ref={box} data-slot="list-detail" data-expanded className="flex h-full w-full overflow-hidden">
      <div className="h-full shrink-0 overflow-y-auto overscroll-contain" style={{ width: pane }}>
        {list(true)}
      </div>
      <div
        role="separator"
        aria-orientation="vertical"
        aria-label={`调整${label}列表宽度`}
        aria-valuemin={A.listMin}
        aria-valuemax={A.listMax}
        aria-valuenow={Math.round(pane)}
        tabIndex={0}
        className="relative w-px shrink-0 cursor-col-resize touch-none bg-divider before:absolute before:inset-y-0 before:-inset-x-2 before:content-['']"
        onPointerDown={(event) => event.currentTarget.setPointerCapture(event.pointerId)}
        onPointerMove={(event) => {
          if (event.currentTarget.hasPointerCapture(event.pointerId)) setCustom(limit(event.clientX - (box.current?.getBoundingClientRect().left ?? 0)));
        }}
        onDoubleClick={() => setCustom(undefined)}
        onKeyDown={(event) => {
          const step = event.key === 'ArrowLeft' ? -16 : event.key === 'ArrowRight' ? 16 : 0;
          if (step) setCustom(limit(pane + step));
        }}
      />
      <div className="h-full min-w-0 flex-1 overflow-y-auto overscroll-contain">{showDetail ? detail : <p className="grid h-full place-items-center text-label2">{placeholder}</p>}</div>
    </div>
  );
}
