import type { LucideIcon, LucideProps } from 'lucide-react';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { cn } from '@/lib/utils';

const I = CoTokens.icon;

const sizes = { toolbar: I.toolbar, desktop: I.desktop, menu: I.menu, inline: I.inline, mini: I.mini } as const;

export type IconProps = Omit<LucideProps, 'size' | 'ref'> & {
  as: LucideIcon;
  size?: keyof typeof sizes | 'density';
  /** 选中态换实心。 */
  filled?: boolean;
  /** 有含义的图标传名称；不传即为装饰，读屏忽略。 */
  label?: string;
};

/** Lucide 功能图标：各尺寸线宽都是 1.4px，圆头，颜色随文字。 */
export function Icon({ as: Glyph, size = 'density', filled = false, label, className, ...props }: IconProps) {
  const box = size === 'density' ? {} : { width: sizes[size], height: sizes[size] };
  return (
    <Glyph
      nonScalingStroke
      strokeWidth={I.stroke}
      {...box}
      fill={filled ? 'currentColor' : 'none'}
      aria-hidden={label ? undefined : true}
      role={label ? 'img' : undefined}
      aria-label={label}
      className={cn('shrink-0', size === 'density' && 'size-(--co-d-icon)', className)}
      {...props}
    />
  );
}
