import { ChevronRight } from 'lucide-react';
import type { ComponentProps, ReactNode } from 'react';
import { cn } from '@/lib/utils';
import { Icon } from './icon';

/** 分组卡片：同组的行拼成一张，首尾圆角、中间细线；组与组之间留 --co-d-group-gap。 */
export function ListGroup({ title, footer, className, children, ...props }: Omit<ComponentProps<'section'>, 'title'> & { title?: ReactNode; footer?: ReactNode }) {
  return (
    <section data-slot="list-group" className={cn('w-full', className)} {...props}>
      {title ? <h2 className="px-4 pb-2 text-pc-label text-label2">{title}</h2> : null}
      <div
        role="list"
        className="co-smooth overflow-hidden rounded-[var(--co-d-card-radius)] bg-card [&>*+*]:before:absolute [&>*+*]:before:inset-x-4 [&>*+*]:before:top-0 [&>*+*]:before:h-px [&>*+*]:before:origin-top [&>*+*]:before:scale-y-[.33] [&>*+*]:before:bg-divider [&>*+*]:before:content-['']"
      >
        {children}
      </div>
      {footer ? <p className="px-4 pt-2 text-d-meta text-label2">{footer}</p> : null}
    </section>
  );
}

export type ListRowProps = {
  title: ReactNode;
  summary?: ReactNode;
  leading?: ReactNode;
  /** 行尾控件（开关、复选框、操作按钮）。 */
  trailing?: ReactNode;
  /** 行尾当前值。 */
  value?: ReactNode;
  onSelect?: () => void;
  href?: string;
  selected?: boolean;
  disabled?: boolean;
  danger?: boolean;
  className?: string;
};

/** 列表行：标题一行、摘要一行；可点的行整行是一个控件，行尾控件独立可聚焦。 */
export function ListRow({ title, summary, leading, trailing, value, onSelect, href, selected, disabled, danger, className }: ListRowProps) {
  const interactive = !disabled && (onSelect || href);
  const body = (
    <>
      {leading ? <span className="shrink-0">{leading}</span> : null}
      <span className="min-w-0 flex-1">
        <span className={cn('line-clamp-2 text-d-title wrap-anywhere', danger ? 'text-error' : 'text-label1', disabled && 'text-label3')}>{title}</span>
        {summary ? <span className="mt-0.5 line-clamp-2 text-d-meta text-label2 wrap-anywhere">{summary}</span> : null}
      </span>
      {value ? <span className="max-w-[45%] shrink-0 truncate text-d-meta text-label2">{value}</span> : null}
      {interactive && !trailing ? <Icon as={ChevronRight} size="inline" className="text-label3" /> : null}
    </>
  );
  const hit = cn('flex min-h-(--co-d-row) w-full min-w-0 flex-1 cursor-default items-center gap-4 px-4 py-2.5 text-left -outline-offset-2', interactive && 'co-state');
  return (
    <div role="listitem" data-slot="list-row" data-selected={selected || undefined} aria-current={selected || undefined} className={cn('relative flex items-center', selected && 'bg-press', className)}>
      {href && !disabled ? (
        <a href={href} className={hit}>
          {body}
        </a>
      ) : interactive ? (
        <button type="button" onClick={onSelect} className={hit}>
          {body}
        </button>
      ) : (
        <div className={hit} aria-disabled={disabled || undefined}>
          {body}
        </div>
      )}
      {trailing ? <span className="shrink-0 pr-4">{trailing}</span> : null}
    </div>
  );
}

/** 独立卡片。卡与卡上下至少 12px、并排至少 8px；不嵌套，不放进对话框与面板。 */
export function Card({ className, ...props }: ComponentProps<'div'>) {
  return <div data-slot="card" className={cn('co-smooth rounded-[var(--co-d-card-radius)] bg-card p-4', className)} {...props} />;
}

/** 空状态：标题写“无 X”，最多一个操作。 */
export function EmptyState({ title, description, illustration, action, className }: { title: string; description?: ReactNode; illustration?: ReactNode; action?: ReactNode; className?: string }) {
  return (
    <div data-slot="empty-state" className={cn('flex min-h-60 flex-col items-center justify-center px-6 pb-[10%] text-center', className)}>
      {illustration ? (
        <div aria-hidden className="mb-6 max-w-[50%]">
          {illustration}
        </div>
      ) : null}
      <p className="max-w-(--co-empty-state-title-max-width) text-[length:var(--co-empty-state-title)] leading-(--co-empty-state-title-line) font-medium text-label1">{title}</p>
      {description ? <p className="mt-2 max-w-(--co-empty-state-title-max-width) text-[length:var(--co-empty-state-subtitle)] leading-(--co-empty-state-subtitle-line) text-label2">{description}</p> : null}
      {action ? <div className="mt-6">{action}</div> : null}
    </div>
  );
}
