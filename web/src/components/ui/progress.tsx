import { Progress as ProgressPrimitive } from 'radix-ui';
import type { ComponentProps } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { cn } from '@/lib/utils';

const P = CoTokens.progress;

export type SpinnerProps = { label?: string; size?: 'small' | 'large'; tone?: 'primary' | 'current'; className?: string };

/** 加载圈：1 秒一圈。减少动态效果时静止，由旁边的文字说明进行中。 */
export function Spinner({ label = '正在加载', size = 'small', tone = 'primary', className }: SpinnerProps) {
  const box = size === 'small' ? P.ringSmall : P.ringLarge;
  const stroke = size === 'small' ? P.ringSmallStroke : P.ringLargeStroke;
  const r = (box - stroke) / 2;
  const length = 2 * Math.PI * r;
  return (
    <span role="status" className={cn('inline-grid place-items-center', tone === 'primary' ? 'text-primary' : 'text-current', className)}>
      <svg width={box} height={box} viewBox={`0 0 ${box} ${box}`} fill="none" aria-hidden className="animate-[co-spin_var(--co-progress-spin-duration)_linear_infinite]">
        <circle cx={box / 2} cy={box / 2} r={r} stroke="currentColor" strokeOpacity={0.15} strokeWidth={stroke} />
        <circle
          cx={box / 2}
          cy={box / 2}
          r={r}
          stroke="currentColor"
          strokeWidth={stroke}
          strokeLinecap="round"
          strokeDasharray={`${(length * P.arcMax) / 360} ${length}`}
        />
      </svg>
      <span className="sr-only">{label}</span>
    </span>
  );
}

export function ProgressBar({ className, value, max = 100, ...props }: ComponentProps<typeof ProgressPrimitive.Root> & { 'aria-label': string }) {
  const ratio = value == null ? 0 : Math.min(1, value / max);
  return (
    <ProgressPrimitive.Root
      data-slot="progress"
      value={value}
      max={max}
      className={cn('h-(--co-progress-bar-height) w-full overflow-hidden rounded-full bg-[var(--co-progress-track)]', className)}
      {...props}
    >
      <ProgressPrimitive.Indicator
        className="h-full w-full origin-left rounded-full bg-primary transition-transform duration-(--co-motion-effects-medium-duration) ease-effects-medium"
        style={{ transform: `scaleX(${ratio})` }}
      />
    </ProgressPrimitive.Root>
  );
}

/** 骨架：与最终内容同尺寸，扫光只在加载期间出现。 */
export function Skeleton({ className, ...props }: ComponentProps<'div'>) {
  return (
    <div
      data-slot="skeleton"
      aria-hidden
      className={cn(
        'animate-[co-skeleton_var(--co-motion-duration-loop)_linear_infinite] rounded-s bg-fill8 bg-[linear-gradient(100deg,transparent_30%,var(--co-color-fill4)_50%,transparent_70%)] bg-size-[200%_100%] bg-no-repeat',
        className,
      )}
      {...props}
    />
  );
}
