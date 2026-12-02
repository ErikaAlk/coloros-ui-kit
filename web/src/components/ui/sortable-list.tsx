import { Accessibility, AutoScroller, Feedback, KeyboardSensor, PointerActivationConstraints, PointerSensor, type DragEndEvent, type DragOverEvent, type DragStartEvent } from '@dnd-kit/dom';
import { isSortable, useSortable } from '@dnd-kit/react/sortable';
import { DragDropProvider } from '@dnd-kit/react';
import { EllipsisVertical, GripVertical } from 'lucide-react';
import { useEffect, useRef, useState, type ReactNode } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { useCoReducedMotion } from '@/lib/motion';
import { cn } from '@/lib/utils';
import { IconButton } from './button';
import { Icon } from './icon';
import { Menu } from './menu';

const D = CoTokens.drag;

type Baked = { easing: string; duration: number };

/** 生成器烘好的弹簧曲线与时长，只能在挂载后从样式表读取。 */
function useBaked(): { settle: Baked; shift: Baked; edge: number } | null {
  const [baked, setBaked] = useState<{ settle: Baked; shift: Baked; edge: number } | null>(null);
  useEffect(() => {
    const style = getComputedStyle(document.documentElement);
    const read = (name: string) => ({ easing: style.getPropertyValue(`${name}-ease`), duration: Number.parseFloat(style.getPropertyValue(`${name}-duration`)) });
    setBaked({ settle: read('--co-drag-settle'), shift: read('--co-drag-shift'), edge: Math.min(0.3, D.edge / window.innerHeight) });
  }, []);
  return baked;
}

export type SortableItem = { id: string; label: string };

export type SortableListProps<T extends SortableItem> = {
  label: string;
  items: readonly T[];
  onReorder: (items: T[]) => void;
  renderItem: (item: T, state: { dragging: boolean }) => ReactNode;
  disabled?: boolean;
  className?: string;
};

export function moveItem<T>(items: readonly T[], from: number, to: number): T[] {
  const next = [...items];
  const [item] = next.splice(from, 1);
  if (item === undefined) return next;
  next.splice(to, 0, item);
  return next;
}

/** 拖拽排序：手柄按下即拖；整行触控长按 250ms 起拖；键盘在手柄上按空格提起、方向键移动、空格放下、Esc 取消；“更多”菜单提供不用拖动的移动方式。 */
export function SortableList<T extends SortableItem>({ label, items, onReorder, renderItem, disabled = false, className }: SortableListProps<T>) {
  const reduced = useCoReducedMotion();
  const baked = useBaked();
  const [announcement, setAnnouncement] = useState('');
  // 触屏长按起拖后，手指再移动时浏览器会接管成页面滚动并取消指针事件；起拖期间拦下 touchmove
  const active = useRef(false);
  useEffect(() => {
    const block = (event: TouchEvent) => {
      if (active.current && event.cancelable) event.preventDefault();
    };
    document.addEventListener('touchmove', block, { passive: false });
    return () => document.removeEventListener('touchmove', block);
  }, []);
  const name = (id: unknown) => items.find((item) => item.id === id)?.label ?? '';
  const position = (index: number) => `第 ${index + 1} 项，共 ${items.length} 项`;

  const move = (from: number, to: number) => {
    const item = items[from];
    if (!item || to < 0 || to >= items.length) return;
    onReorder(moveItem(items, from, to));
    setAnnouncement(`${item.label}已移到${position(to)}`);
  };

  return (
    <DragDropProvider
      sensors={[
        PointerSensor.configure({
          // 整行都能起拖；手柄留给键盘。行内的其他按钮按默认规则照常点击，不起拖
          activatorElements: (source) => [source.element],
          activationConstraints: (event, source) => {
            if (source.handle && event.target instanceof Node && source.handle.contains(event.target)) return undefined;
            return event.pointerType === 'mouse'
              ? [new PointerActivationConstraints.Distance({ value: D.startDistance })]
              : [new PointerActivationConstraints.Delay({ value: D.longPress, tolerance: D.longPressSlop })];
          },
        }),
        KeyboardSensor,
      ]}
      plugins={(defaults) => [
        ...defaults,
        AutoScroller.configure({ threshold: { x: 0, y: baked?.edge ?? 0 } }),
        Feedback.configure({ dropAnimation: reduced || !baked ? null : baked.settle }),
        Accessibility.configure({
          screenReaderInstructions: { draggable: '按空格提起，用方向键移动，再按空格放下，按 Esc 取消' },
          announcements: {
            dragstart: ({ operation: { source } }: DragStartEvent) => (source ? `已提起${name(source.id)}` : undefined),
            dragover: ({ operation: { source } }: DragOverEvent) => (isSortable(source) ? `${name(source.id)}，${position(source.index)}` : undefined),
            dragend: ({ operation: { source }, canceled }: DragEndEvent) => {
              if (!isSortable(source)) return undefined;
              return canceled ? `已取消移动${name(source.id)}` : `${name(source.id)}已放到${position(source.index)}`;
            },
          },
        }),
      ]}
      onDragStart={() => {
        active.current = true;
      }}
      onDragEnd={(event) => {
        active.current = false;
        const { source } = event.operation;
        if (event.canceled || !isSortable(source)) return;
        if (source.initialIndex !== source.index) onReorder(moveItem(items, source.initialIndex, source.index));
      }}
    >
      <ul data-slot="sortable-list" aria-label={label} className={cn('co-smooth relative m-0 list-none overflow-clip rounded-[var(--co-d-card-radius)] bg-card p-0', className)}>
        {items.map((item, index) => (
          <Row key={item.id} item={item} index={index} count={items.length} disabled={disabled} shift={reduced ? null : (baked?.shift ?? null)} onMove={move}>
            {renderItem}
          </Row>
        ))}
      </ul>
      <p role="status" className="sr-only">
        {announcement}
      </p>
    </DragDropProvider>
  );
}

function Row<T extends SortableItem>({
  item,
  index,
  count,
  disabled,
  shift,
  onMove,
  children,
}: {
  item: T;
  index: number;
  count: number;
  disabled: boolean;
  shift: Baked | null;
  onMove: (from: number, to: number) => void;
  children: SortableListProps<T>['renderItem'];
}) {
  const { ref, handleRef, isDragging, isDropping } = useSortable({
    id: item.id,
    index,
    disabled,
    transition: shift ? { ...shift, idle: true } : null,
  });
  const lifted = isDragging || isDropping;
  return (
    <li
      ref={ref}
      data-slot="sortable-row"
      data-dragging={isDragging || undefined}
      className={cn(
        'group/row relative flex min-h-(--co-d-row) items-center gap-2 pr-1 pl-4 select-none',
        '[&:not(:first-child)]:before:absolute [&:not(:first-child)]:before:inset-x-4 [&:not(:first-child)]:before:top-0 [&:not(:first-child)]:before:h-px [&:not(:first-child)]:before:scale-y-[.33] [&:not(:first-child)]:before:bg-divider',
        'transition-[scale,box-shadow,border-radius] duration-(--co-drag-lift-duration) ease-(--co-drag-lift-ease)',
        lifted && 'z-10 rounded-[var(--co-d-card-radius)] bg-surface-top shadow-floating before:opacity-0',
        isDragging && 'scale-(--co-drag-lift-scale)',
      )}
    >
      <div className="min-w-0 flex-1 py-2">{children(item, { dragging: isDragging })}</div>
      <Menu
        label={`移动${item.label}`}
        trigger={
          <IconButton label={`移动${item.label}`} disabled={disabled} className="not-group-hover/row:pointer-fine:opacity-0 focus-visible:opacity-100! data-[state=open]:opacity-100!">
            <Icon as={EllipsisVertical} size="menu" />
          </IconButton>
        }
        items={[
          { label: '移到最前', disabled: index === 0, onSelect: () => onMove(index, 0) },
          { label: '上移', disabled: index === 0, onSelect: () => onMove(index, index - 1) },
          { label: '下移', disabled: index === count - 1, onSelect: () => onMove(index, index + 1) },
          { label: '移到最后', disabled: index === count - 1, onSelect: () => onMove(index, count - 1) },
        ]}
      />
      <button
        ref={handleRef}
        type="button"
        disabled={disabled}
        aria-label={`拖动排序：${item.label}`}
        className="grid size-(--co-d-handle) shrink-0 cursor-grab touch-none place-items-center rounded-full text-label2 -outline-offset-2 active:cursor-grabbing disabled:text-label3"
      >
        <Icon as={GripVertical} size="menu" />
      </button>
    </li>
  );
}
