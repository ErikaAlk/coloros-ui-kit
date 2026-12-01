import { cva, type VariantProps } from 'class-variance-authority';
import { Slot } from 'radix-ui';
import type { ComponentProps } from 'react';
import { pressScaleHandler } from '@/lib/motion';
import { cn } from '@/lib/utils';
import { Spinner } from './progress';

export const buttonVariants = cva(
  'co-press co-state relative inline-flex shrink-0 cursor-default items-center justify-center gap-2 rounded-full whitespace-nowrap select-none disabled:pointer-events-none aria-disabled:pointer-events-none',
  {
    variants: {
      variant: {
        primary:
          'bg-primary text-on-primary disabled:bg-primary-disabled disabled:text-[var(--co-button-on-primary-disabled)] aria-disabled:bg-primary-disabled',
        secondary:
          'bg-(--co-secondary-bg) text-label1 disabled:bg-[var(--co-button-secondary-disabled-bg)] disabled:text-[var(--co-button-secondary-text-disabled)]',
        text: 'bg-transparent text-primary-text disabled:text-label3',
        danger: 'bg-(--co-secondary-bg) text-error disabled:text-label3',
        ghost: 'bg-transparent text-label1 disabled:text-label3',
      },
      size: {
        default:
          'h-(--co-d-button) min-w-(--co-d-button-min) px-(--co-d-button-pad) text-[length:var(--co-d-button-text)] font-medium',
        small: 'h-(--co-d-button-small) px-(--co-button-small-padding-h) text-[length:var(--co-desktop-body)] font-medium',
        icon: 'size-(--co-d-icon-button)',
      },
    },
    defaultVariants: { variant: 'secondary', size: 'default' },
  },
);

export type ButtonProps = ComponentProps<'button'> &
  VariantProps<typeof buttonVariants> & {
    asChild?: boolean;
    /** 进行中：保留宽度，文字换成加载圈，读屏读出 loadingLabel。 */
    loading?: boolean;
    loadingLabel?: string;
  };

export function Button({ className, variant, size, asChild, loading = false, loadingLabel = '正在加载', disabled, children, onPointerDown, type, ...props }: ButtonProps) {
  const Comp = asChild ? Slot.Root : 'button';
  return (
    <Comp
      data-slot="button"
      type={asChild ? undefined : (type ?? 'button')}
      disabled={asChild ? undefined : disabled}
      aria-busy={loading || undefined}
      aria-disabled={loading || undefined}
      className={cn(buttonVariants({ variant, size }), className)}
      onPointerDown={(event) => {
        pressScaleHandler(event);
        onPointerDown?.(event);
      }}
      {...props}
      onClick={loading ? (event) => event.preventDefault() : props.onClick}
    >
      {loading && !asChild ? (
        <>
          <span className="invisible inline-flex items-center gap-2">{children}</span>
          <span className="absolute inset-0 grid place-items-center">
            <Spinner label={loadingLabel} tone="current" />
          </span>
        </>
      ) : (
        children
      )}
    </Comp>
  );
}

export type IconButtonProps = Omit<ButtonProps, 'size' | 'children' | 'aria-label'> & { label: string; children: ButtonProps['children'] };

/** 纯图标按钮：必须给名称。 */
export function IconButton({ label, variant = 'ghost', ...props }: IconButtonProps) {
  return <Button aria-label={label} size="icon" variant={variant} {...props} />;
}
