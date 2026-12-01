import { AlertDialog } from 'radix-ui';
import { AnimatePresence, motion } from 'motion/react';
import { useRef, type ReactNode } from 'react';
import { useReturnFocus } from '@/hooks/use-return-focus';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { useCoTransition } from '@/lib/motion';
import { cn } from '@/lib/utils';
import { Button } from './button';

const D = CoTokens.dialog;

export type ConfirmDialogProps = {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  /** 问句，写动作、数量、对象：“要删除 3 篇便签吗？” */
  title: string;
  /** 范围、去向、保留期或不可逆后果，单句不加句号。 */
  description?: ReactNode;
  /** 一个输入框以内的内容。 */
  children?: ReactNode;
  cancelLabel?: string;
  /** 具体动作，不写“确定”。 */
  actionLabel: string;
  onAction: () => void;
  danger?: boolean;
  loading?: boolean;
  disabled?: boolean;
};

/** 确认对话框：窗口居中，最宽 360；危险动作默认聚焦“取消”，普通动作按 Enter 触发。 */
export function ConfirmDialog({ open, onOpenChange, title, description, children, cancelLabel = '取消', actionLabel, onAction, danger = false, loading = false, disabled = false }: ConfirmDialogProps) {
  const { curve, spring } = useCoTransition();
  const action = useRef<HTMLButtonElement>(null);
  const focus = useReturnFocus();
  return (
    <AlertDialog.Root open={open} onOpenChange={(next) => !loading && onOpenChange(next)}>
      <AnimatePresence>
        {open ? (
          <AlertDialog.Portal forceMount>
            <AlertDialog.Overlay asChild forceMount>
              <motion.div
                className="fixed inset-0 z-50 bg-scrim"
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
                exit={{ opacity: 0 }}
                transition={curve(D.enterCurve, D.enterDuration)}
              />
            </AlertDialog.Overlay>
            <div className="pointer-events-none fixed inset-0 z-50 grid place-items-center p-4 pb-[max(1rem,env(safe-area-inset-bottom))]">
              <AlertDialog.Content
                asChild
                forceMount
                onCloseAutoFocus={focus.restore}
                onOpenAutoFocus={(event) => {
                  focus.remember();
                  if (danger || children) return;
                  event.preventDefault();
                  action.current?.focus();
                }}
                {...(description ? {} : { 'aria-describedby': undefined })}
              >
                <motion.div
                  data-slot="dialog"
                  className="co-float co-smooth pointer-events-auto flex max-h-[min(var(--co-dialog-max-height),calc(100dvh-2rem))] w-full max-w-(--co-dialog-max-width) flex-col rounded-[var(--co-d-dialog-radius)] [--co-float-base:var(--co-color-surface)]"
                  initial={{ opacity: 0, scale: D.enterScale }}
                  animate={{ opacity: 1, scale: 1, transition: curve(D.enterCurve, D.enterDuration) }}
                  exit={{ opacity: 0, transition: curve(D.exitCurve, D.exitDurationCenter) }}
                  transition={spring(CoTokens.motion.spatial.medium)}
                >
                  <div className="min-h-0 overflow-y-auto overscroll-contain px-6 pt-6 pb-4">
                    <AlertDialog.Title className="text-center text-[length:var(--co-desktop-section-title)] leading-(--co-desktop-section-title-line) font-semibold text-balance">{title}</AlertDialog.Title>
                    {description ? <AlertDialog.Description className="mt-1.5 text-center text-d-meta text-label2">{description}</AlertDialog.Description> : null}
                    {children ? <div className="mt-4">{children}</div> : null}
                  </div>
                  <div className="flex flex-wrap gap-2 px-4 pt-1 pb-4 *:flex-1 *:basis-32">
                    <AlertDialog.Cancel asChild>
                      <Button disabled={loading}>{cancelLabel}</Button>
                    </AlertDialog.Cancel>
                    <Button ref={action} variant={danger ? 'danger' : 'primary'} loading={loading} disabled={disabled} onClick={onAction} className={cn(danger && 'font-medium')}>
                      {actionLabel}
                    </Button>
                  </div>
                </motion.div>
              </AlertDialog.Content>
            </div>
          </AlertDialog.Portal>
        ) : null}
      </AnimatePresence>
    </AlertDialog.Root>
  );
}
