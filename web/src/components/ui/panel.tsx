import { Dialog } from 'radix-ui';
import { AnimatePresence, animate, motion, useDragControls, useMotionValue, useTransform, type ValueAnimationTransition } from 'motion/react';
import { useEffect, useRef, useState, type ReactNode } from 'react';
import { useReturnFocus } from '@/hooks/use-return-focus';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { coPanelSpring, springOptions, useCoTransition, useMediaQuery } from '@/lib/motion';
import { Button } from './button';

const P = CoTokens.panel;
const G = CoTokens.motion.gesture;
const settle: ValueAnimationTransition<number> = { type: 'spring', ...springOptions(P.settle) };

export type PanelProps = {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title: string;
  children: ReactNode;
  /** 左侧按钮：“取消”放弃改动，“关闭”只关只读内容。 */
  dismissLabel?: string;
  doneLabel?: string;
  onDone?: () => void;
  doneDisabled?: boolean;
  /** 有未保存改动：下拉、点遮罩、按 Esc 或点关闭按钮第一次只提示，同一种方式再做一次才关闭；换一种方式时重新提示。 */
  dirty?: boolean;
  footer?: ReactNode;
};

/** 面板：窗口宽 < 600 从底部滑入、可下拉关闭；≥ 600 居中浮起，最宽 540、最高 800。 */
export function Panel({ open, onOpenChange, title, children, dismissLabel = '取消', doneLabel = '完成', onDone, doneDisabled, dirty = false, footer }: PanelProps) {
  const { reduced, spring } = useCoTransition();
  const drag = useDragControls();
  const y = useMotionValue(0);
  const card = useRef<HTMLDivElement>(null);
  // 服务端渲染与水合时按非紧凑处理，挂载后按实际窗口宽度切换
  const sheet = useMediaQuery(`(width < ${CoTokens.layout.medium}px)`);
  // 有未保存改动时第一次关闭只提示，提示写的是用户刚才用的那个关闭方式；换一种方式关闭时提示随之更新，同一种方式再做一次才关闭
  const [armed, setArmed] = useState<keyof typeof again | null>(null);
  const source = useRef<keyof typeof again>('button');
  const focus = useReturnFocus();
  const scrim = useTransform(y, (value) => 1 - Math.min(1, Math.max(0, value) / (card.current?.offsetHeight ?? 1)));

  useEffect(() => {
    if (open) {
      y.set(0);
      setArmed(null);
    }
  }, [open, y]);

  const again = { drag: '再次下拉关闭', escape: '再按一次 Esc 关闭', outside: '再点一次空白处关闭', button: `再点一次“${dismissLabel}”关闭` };
  const request = (from: keyof typeof again = source.current) => {
    if (dirty && armed !== from) {
      setArmed(from);
      return false;
    }
    onOpenChange(false);
    return true;
  };
  const ratio = () => (card.current ? Math.min(1, card.current.offsetHeight / window.innerHeight) : 1);

  return (
    <Dialog.Root open={open} onOpenChange={(next) => (next ? onOpenChange(true) : request())}>
      <AnimatePresence>
        {open ? (
          <Dialog.Portal forceMount>
            <Dialog.Overlay asChild forceMount>
              <motion.div className="fixed inset-0 z-50" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={spring(coPanelSpring(0.5, true))}>
                <motion.div className="size-full bg-scrim" style={{ opacity: scrim }} />
              </motion.div>
            </Dialog.Overlay>
            <div className="pointer-events-none fixed inset-0 z-50 flex items-end justify-center medium:items-center medium:p-6">
              <Dialog.Content
                asChild
                forceMount
                aria-describedby={undefined}
                onOpenAutoFocus={focus.remember}
                onCloseAutoFocus={focus.restore}
                onEscapeKeyDown={(event) => {
                  // 按住不放时的自动重复不算第二次：松开后再按一次才关闭
                  if (event.repeat) {
                    event.preventDefault();
                    return;
                  }
                  source.current = 'escape';
                }}
                onPointerDownOutside={() => {
                  source.current = 'outside';
                }}
              >
                <motion.div
                  className="flex w-full justify-center"
                  initial={sheet ? { y: '100%' } : { opacity: 0, scale: CoTokens.dialog.enterScale }}
                  animate={sheet ? { y: '0%', transition: spring(coPanelSpring(0.6, true)) } : { opacity: 1, scale: 1, transition: spring({ bounce: 0, response: P.enterResponseMin }) }}
                  exit={sheet ? { y: '100%', transition: spring(coPanelSpring(ratio(), false)) } : { opacity: 0, scale: CoTokens.dialog.enterScale, transition: spring({ bounce: 0, response: P.exitResponseMin }) }}
                >
                <motion.div
                  ref={card}
                  data-slot="panel"
                  className="co-smooth pointer-events-auto flex max-h-[calc(100dvh-var(--co-panel-top-min))] w-full flex-col rounded-t-[var(--co-panel-corner-radius-no-smooth)] bg-surface shadow-floating medium:max-h-[min(var(--co-layout-panel-max-height),calc(100dvh-3rem))] medium:max-w-(--co-layout-panel-max) medium:rounded-[var(--co-d-dialog-radius)]"
                  style={{ y }}
                  drag={sheet ? 'y' : false}
                  dragControls={drag}
                  dragListener={false}
                  dragConstraints={{ top: 0 }}
                  dragElastic={{ top: P.dragDamping * 0.5, bottom: 0 }}
                  dragMomentum={false}
                  onDragEnd={(_, info) => {
                    const height = card.current?.offsetHeight ?? 1;
                    const leaving = info.velocity.y > G.dismissVelocity || info.offset.y > height / 2;
                    if (leaving && request('drag')) return;
                    if (reduced) y.set(0);
                    else animate(y, 0, { ...settle, velocity: info.velocity.y });
                  }}
                >
                  <div
                    className="touch-none pt-1 select-none medium:hidden"
                    onPointerDown={(event) => sheet && drag.start(event)}
                    aria-hidden
                  >
                    <div className="mx-auto flex h-(--co-panel-handle-area-height) items-center justify-center">
                      <div className="h-(--co-panel-handle-height) w-(--co-panel-handle-width) rounded-full bg-control-track" />
                    </div>
                  </div>
                  {/* 用鼠标下拉时指针会经过标题，标题行不参与文字选择 */}
                  <div className="grid grid-cols-[1fr_auto_1fr] items-center gap-2 px-4 pb-2 select-none medium:pt-4">
                    <Dialog.Close asChild>
                      <Button
                        variant="text"
                        className="justify-self-start px-2"
                        onClick={() => {
                          source.current = 'button';
                        }}
                        onKeyDown={(event) => {
                          // 按住回车时的自动重复不再触发点击
                          if (event.repeat) event.preventDefault();
                        }}
                      >
                        {dismissLabel}
                      </Button>
                    </Dialog.Close>
                    <Dialog.Title className="truncate text-center text-[length:var(--co-desktop-section-title)] leading-(--co-desktop-section-title-line) font-semibold">{title}</Dialog.Title>
                    {onDone ? (
                      <Button variant="text" className="justify-self-end px-2" disabled={doneDisabled} onClick={onDone}>
                        {doneLabel}
                      </Button>
                    ) : (
                      <span />
                    )}
                  </div>
                  <p role="status" className="text-center text-d-meta text-label2 select-none empty:hidden">
                    {armed ? again[armed] : ''}
                  </p>
                  <div className="min-h-0 flex-1 overflow-y-auto overscroll-contain px-6 pt-2 pb-6">{children}</div>
                  {footer ? <div className="flex gap-2 px-6 pb-[max(1.5rem,env(safe-area-inset-bottom))] *:flex-1">{footer}</div> : null}
                </motion.div>
                </motion.div>
              </Dialog.Content>
            </div>
          </Dialog.Portal>
        ) : null}
      </AnimatePresence>
    </Dialog.Root>
  );
}
