import { Clock } from 'lucide-react';
import { Label as LabelPrimitive, Popover as PopoverPrimitive } from 'radix-ui';
import { AnimatePresence, motion } from 'motion/react';
import { useEffect, useId, useLayoutEffect, useRef, useState, type CSSProperties, type KeyboardEvent, type Ref } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { useCoCollisionPadding } from '@/lib/floating';
import { cn } from '@/lib/utils';
import { IconButton } from './button';
import { FieldFrame, useField, type FieldProps } from './field';
import { Icon } from './icon';
import { menuSurface, useMenuMotion } from './menu';

const P = CoTokens.picker;

export type CoTime = { hour: number; minute: number };

const two = (n: number) => String(n).padStart(2, '0');
const range = (count: number, step = 1) => Array.from({ length: Math.ceil(count / step) }, (_, i) => i * step);

type PartProps = {
  ref: Ref<HTMLInputElement>;
  id?: string;
  label: string;
  value: number;
  options: readonly number[];
  max: number;
  disabled?: boolean;
  invalid: boolean;
  describedBy?: string;
  onChange: (value: number) => void;
  /** 输满后或按左右键时移到相邻的一段。 */
  onMove: (direction: -1 | 1) => void;
};

/** 时间的一段：数字直接输入，上下键增减，Home / End 到首尾。 */
function Part({ ref, id, label, value, options, max, disabled, invalid, describedBy, onChange, onMove }: PartProps) {
  const [draft, setDraft] = useState<string | null>(null);
  const input = useRef<HTMLInputElement | null>(null);
  const last = options.at(-1) ?? 0;
  const step = (options[1] ?? 1) - (options[0] ?? 0);
  const turn = (by: number) => options[(Math.round(value / step) + by + options.length) % options.length] ?? 0;
  useLayoutEffect(() => {
    if (draft === null && document.activeElement === input.current) input.current?.select();
  }, [draft, value]);
  const type = (text: string) => {
    const digits = text.replace(/\D/g, '').slice(-2);
    const kept = Number(digits) > max ? digits.slice(-1) : digits;
    if (kept === '') {
      setDraft('');
      return;
    }
    onChange(Math.min(last, Math.round(Number(kept) / step) * step));
    const full = kept.length === 2 || Number(kept) * 10 > max;
    setDraft(full ? null : kept);
    if (full) onMove(1);
  };
  const key = (event: KeyboardEvent) => {
    const actions: Record<string, () => void> = {
      ArrowUp: () => onChange(turn(1)),
      ArrowDown: () => onChange(turn(-1)),
      Home: () => onChange(0),
      End: () => onChange(last),
      ArrowLeft: () => onMove(-1),
      ArrowRight: () => onMove(1),
    };
    const action = actions[event.key];
    if (!action) return;
    event.preventDefault();
    setDraft(null);
    action();
  };
  return (
    <input
      ref={(el) => {
        input.current = el;
        if (typeof ref === 'function') ref(el);
        else if (ref) ref.current = el;
      }}
      id={id}
      type="text"
      inputMode="numeric"
      autoComplete="off"
      role="spinbutton"
      aria-label={label}
      aria-valuenow={value}
      aria-valuemin={0}
      aria-valuemax={max}
      aria-valuetext={two(value)}
      aria-invalid={invalid || undefined}
      aria-describedby={describedBy}
      disabled={disabled}
      value={draft ?? two(value)}
      onFocus={(event) => event.currentTarget.select()}
      onBlur={() => setDraft(null)}
      onChange={(event) => type(event.target.value)}
      onKeyDown={key}
      className={cn(
        'h-(--co-d-input) w-[max(2rem,calc(var(--co-d-input)-4px))] rounded-m bg-transparent text-d-body text-label1 tabular-nums caret-primary -outline-offset-2 disabled:text-[var(--co-input-text-disabled)]',
        max === 23 ? 'pr-0.5 text-right' : 'pl-0.5 text-left',
      )}
    />
  );
}

type ColumnProps = { ref?: Ref<HTMLDivElement>; label: string; options: readonly number[]; value: number; onChange: (value: number) => void; onMove: (direction: -1 | 1) => void; onDone: () => void };

/** 滚轮列（COUINumberPicker，spec 05 §8）：可见 3 行，停在中间的就是当前值。 */
function Column({ ref, label, options, value, onChange, onMove, onDone }: ColumnProps) {
  const id = useId();
  const list = useRef<HTMLDivElement | null>(null);
  const idle = useRef(0);
  const index = options.indexOf(value);
  // 方向键与点按是高频操作，直接到位（spec 12 §1.1），只有手指和滚轮的滚动带惯性
  useLayoutEffect(() => {
    const el = list.current;
    if (el && Math.round(el.scrollTop / P.rowHeight) !== index) el.scrollTop = index * P.rowHeight;
  }, [index]);
  useEffect(() => () => window.clearTimeout(idle.current), []);
  const settle = () => {
    window.clearTimeout(idle.current);
    idle.current = window.setTimeout(() => {
      const next = options[Math.round((list.current?.scrollTop ?? 0) / P.rowHeight)];
      if (next !== undefined && next !== value) onChange(next);
    }, CoTokens.motion.duration.moment);
  };
  const key = (event: KeyboardEvent) => {
    const at = (i: number) => onChange(options[Math.min(options.length - 1, Math.max(0, i))] ?? value);
    const actions: Record<string, () => void> = {
      ArrowUp: () => at(index - 1),
      ArrowDown: () => at(index + 1),
      Home: () => at(0),
      End: () => at(options.length - 1),
      ArrowLeft: () => onMove(-1),
      ArrowRight: () => onMove(1),
      Enter: onDone,
    };
    const action = actions[event.key];
    if (!action) return;
    event.preventDefault();
    action();
  };
  return (
    <div
      ref={(el) => {
        list.current = el;
        if (typeof ref === 'function') ref(el);
        else if (ref) ref.current = el;
      }}
      role="listbox"
      tabIndex={0}
      aria-label={label}
      aria-activedescendant={`${id}-${value}`}
      onScroll={settle}
      onKeyDown={key}
      className="snap-y snap-mandatory overflow-y-auto overscroll-contain rounded-m -outline-offset-2 [scrollbar-width:none]"
      // 高度取 --co-wheel-height（见 TimeField）：窗口矮时少露几行，上下留白让选中行始终居中
      style={{ height: 'var(--co-wheel-height)', width: CoTokens.dateTimePicker.hourWidth, paddingBlock: `calc((var(--co-wheel-height) - ${P.rowHeight}px) / 2)` }}
    >
      {options.map((option) => (
        <div
          key={option}
          id={`${id}-${option}`}
          role="option"
          aria-selected={option === value}
          onClick={() => onChange(option)}
          className={cn(
            'grid cursor-default snap-center place-items-center font-medium tabular-nums select-none',
            option === value ? 'text-[length:var(--co-picker-selected-text-size)] text-label1' : 'text-[length:var(--co-picker-text-size)] text-label2',
          )}
          style={{ height: P.rowHeight }}
        >
          {two(option)}
        </div>
      ))}
    </div>
  );
}

export type TimeFieldProps = FieldProps & {
  value: CoTime;
  onValueChange: (value: CoTime) => void;
  disabled?: boolean;
  minuteStep?: number;
  defaultOpen?: boolean;
};

/** 时间输入：24 小时制，时、分各一段可直接输入；时钟按钮打开滚轮选择。 */
export function TimeField({ label, error, hint, className, value, onValueChange, disabled, minuteStep = 1, defaultOpen = false }: TimeFieldProps) {
  const ids = useField({ error, hint });
  const [open, setOpen] = useState(defaultOpen);
  const anchor = useRef<HTMLDivElement>(null);
  const hour = useRef<HTMLInputElement>(null);
  const minute = useRef<HTMLInputElement>(null);
  const hourColumn = useRef<HTMLDivElement>(null);
  const minuteColumn = useRef<HTMLDivElement>(null);
  const padding = useCoCollisionPadding(anchor, open);
  const animation = useMenuMotion();
  const hours = range(24);
  const minutes = range(60, minuteStep);
  // 两列滚轮各自延后提交，合并时取最新值
  const latest = useRef(value);
  useLayoutEffect(() => {
    latest.current = value;
  }, [value]);
  const update = (change: Partial<CoTime>) => {
    latest.current = { ...latest.current, ...change };
    onValueChange(latest.current);
  };
  const setHour = (next: number) => update({ hour: next });
  const setMinute = (next: number) => update({ minute: next });
  const part = { disabled, invalid: Boolean(error), describedBy: ids.describedBy };
  return (
    <FieldFrame ids={ids} error={error} hint={hint} className={className}>
      <PopoverPrimitive.Root open={open} onOpenChange={setOpen} modal>
        <PopoverPrimitive.Anchor asChild>
          {/* 与提醒表单的列表行一致：标题靠左，时刻和时钟按钮靠右，下划线与上下的输入框相连 */}
          <div ref={anchor} role="group" aria-label={label} data-slot="time-field" className="flex min-h-(--co-d-row) w-full items-center gap-1">
            <LabelPrimitive.Root
              htmlFor={ids.id}
              className={cn('min-w-0 flex-1 truncate text-d-body', disabled ? 'text-[var(--co-input-text-disabled)]' : error ? 'text-error' : 'text-label1')}
            >
              {label}
            </LabelPrimitive.Root>
            <Part ref={hour} id={ids.id} label={`${label}，小时`} value={value.hour} options={hours} max={23} onChange={setHour} onMove={(by) => by > 0 && minute.current?.focus()} {...part} />
            <span aria-hidden className={cn('text-d-body', disabled ? 'text-[var(--co-input-text-disabled)]' : 'text-label1')}>
              :
            </span>
            <Part ref={minute} label={`${label}，分钟`} value={value.minute} options={minutes} max={59} onChange={setMinute} onMove={(by) => by < 0 && hour.current?.focus()} {...part} />
            <PopoverPrimitive.Trigger asChild>
              {/* 按钮右侧外扩到行尾，时钟图标的右边缘与下划线末端对齐 */}
              <IconButton label={`选择${label}`} disabled={disabled} className="-me-[calc((var(--co-d-icon-button)-var(--co-icon-menu))/2)]">
                <Icon as={Clock} size="menu" />
              </IconButton>
            </PopoverPrimitive.Trigger>
          </div>
        </PopoverPrimitive.Anchor>
        <AnimatePresence>
          {open ? (
            <PopoverPrimitive.Portal forceMount>
              <PopoverPrimitive.Content
                asChild
                forceMount
                align="end"
                sideOffset={CoTokens.floating.gap}
                collisionPadding={padding}
                sticky="always"
                aria-label={`选择${label}`}
                onOpenAutoFocus={(event) => {
                  event.preventDefault();
                  hourColumn.current?.focus();
                }}
              >
                <motion.div
                  data-slot="time-picker"
                  className={cn(menuSurface, 'min-w-0 px-4')}
                  {...animation}
                  // 滚轮高度不超过可用高度：平时露 3 行，矮窗口（横屏键盘、分屏）少露到 1 行，仍可滚动和用方向键选择。
                  // Radix 第一次测量前还没有 --radix-popper-available-height，按完整 3 行排，滚轮挂载时才能滚到当前值
                  style={{
                    ...animation.style,
                    '--co-wheel-height': `clamp(${P.rowHeight}px, calc(var(--radix-popper-available-height, ${P.rowHeight * P.rows + 2 * CoTokens.popupMenu.listPaddingV}px) - ${2 * CoTokens.popupMenu.listPaddingV}px), ${P.rowHeight * P.rows}px)`,
                  } as CSSProperties}
                >
                  <div className="relative flex">
                    <div
                      aria-hidden
                      className="pointer-events-none absolute inset-x-0 top-1/2 -translate-y-1/2 border-y border-[var(--co-picker-line)]"
                      style={{ height: P.bandHalf * 2 }}
                    />
                    <Column ref={hourColumn} label="小时" options={hours} value={value.hour} onChange={setHour} onMove={(by) => by > 0 && minuteColumn.current?.focus()} onDone={() => setOpen(false)} />
                    <Column ref={minuteColumn} label="分钟" options={minutes} value={value.minute} onChange={setMinute} onMove={(by) => by < 0 && hourColumn.current?.focus()} onDone={() => setOpen(false)} />
                  </div>
                </motion.div>
              </PopoverPrimitive.Content>
            </PopoverPrimitive.Portal>
          ) : null}
        </AnimatePresence>
      </PopoverPrimitive.Root>
    </FieldFrame>
  );
}
