import { Check, Minus } from 'lucide-react';
import { Checkbox as CheckboxPrimitive, RadioGroup as RadioPrimitive, Slider as SliderPrimitive, Switch as SwitchPrimitive, ToggleGroup } from 'radix-ui';
import { motion } from 'motion/react';
import { useId, type ComponentProps, type ReactNode } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { pressScaleHandler, useCoTransition } from '@/lib/motion';
import { cn } from '@/lib/utils';
import { Icon } from './icon';

/** 开关：44×24，拨动弹簧 (0.3, 0.4)。 */
export function Switch({ className, ...props }: ComponentProps<typeof SwitchPrimitive.Root>) {
  return (
    <SwitchPrimitive.Root
      data-slot="switch"
      className={cn(
        'peer relative inline-flex h-(--co-switch-height) w-(--co-switch-width) shrink-0 cursor-default items-center rounded-full bg-control-track transition-colors duration-(--co-motion-effects-medium-duration) ease-effects-medium data-[state=checked]:bg-primary disabled:opacity-50',
        className,
      )}
      {...props}
    >
      <SwitchPrimitive.Thumb className="block size-(--co-switch-thumb-size) translate-x-(--co-switch-thumb-padding) rounded-full bg-[var(--co-switch-thumb)] shadow-[0_1px_2px_var(--co-switch-thumb-shadow-color)] transition-transform duration-(--co-switch-toggle-duration) ease-(--co-switch-toggle-ease) data-[state=checked]:translate-x-[calc(var(--co-switch-width)-var(--co-switch-thumb-size)-var(--co-switch-thumb-padding))]" />
    </SwitchPrimitive.Root>
  );
}

export function Checkbox({ className, ...props }: ComponentProps<typeof CheckboxPrimitive.Root>) {
  return (
    <CheckboxPrimitive.Root
      data-slot="checkbox"
      className={cn(
        'group relative grid size-(--co-checkbox-icon-size) shrink-0 cursor-default place-items-center rounded-xs disabled:opacity-50',
        className,
      )}
      {...props}
    >
      <span className="grid size-[18px] place-items-center rounded-xs border-[1.3px] border-[var(--co-checkbox-unchecked-color)] text-[var(--co-checkbox-mark)] transition-colors duration-(--co-motion-effects-medium-duration) group-data-[state=checked]:border-primary group-data-[state=checked]:bg-primary group-data-[state=indeterminate]:border-primary group-data-[state=indeterminate]:bg-primary">
        <CheckboxPrimitive.Indicator>
          <Icon as={Check} size="mini" strokeWidth={2} className="hidden group-data-[state=checked]:block" />
          <Icon as={Minus} size="mini" strokeWidth={2} className="hidden group-data-[state=indeterminate]:block" />
        </CheckboxPrimitive.Indicator>
      </span>
    </CheckboxPrimitive.Root>
  );
}

export function RadioGroup({ className, ...props }: ComponentProps<typeof RadioPrimitive.Root>) {
  return <RadioPrimitive.Root data-slot="radio-group" className={cn('flex flex-col', className)} {...props} />;
}

/** 单选行：整行可点，单选圆在行尾（spec 04 §1.1）。 */
export function RadioRow({ className, children, description, ...props }: ComponentProps<typeof RadioPrimitive.Item> & { description?: ReactNode }) {
  return (
    <RadioPrimitive.Item
      data-slot="radio-row"
      className={cn(
        'co-state group flex min-h-(--co-d-row) w-full cursor-default items-center gap-4 rounded-m px-4 py-2 text-left disabled:text-label3',
        className,
      )}
      {...props}
    >
      <span className="min-w-0 flex-1">
        <span className="block text-d-title">{children}</span>
        {description ? <span className="block text-d-meta text-label2">{description}</span> : null}
      </span>
      <span className="grid size-5 shrink-0 place-items-center rounded-full border-[1.3px] border-label3 transition-colors duration-(--co-motion-effects-medium-duration) group-data-[state=checked]:border-primary group-data-[state=checked]:bg-primary">
        <RadioPrimitive.Indicator className="block size-2.5 rounded-full bg-on-primary" />
      </span>
    </RadioPrimitive.Item>
  );
}

export type SegmentedOption = { value: string; label: ReactNode; disabled?: boolean };

/** 分段按钮：2 至 4 个互斥短选项，指示器弹簧 (0.1, 0.4)。 */
export function Segmented({
  options,
  value,
  onValueChange,
  label,
  disabled,
  className,
}: {
  options: readonly SegmentedOption[];
  value: string;
  onValueChange: (value: string) => void;
  label: string;
  disabled?: boolean;
  className?: string;
}) {
  const id = useId();
  const { spring } = useCoTransition();
  return (
    <ToggleGroup.Root
      type="single"
      aria-label={label}
      value={value}
      disabled={disabled}
      onValueChange={(next) => next && onValueChange(next)}
      data-slot="segmented"
      className={cn('relative isolate flex h-(--co-d-segment) w-full rounded-full bg-[var(--co-segment-bg)] p-(--co-segment-indicator-inset)', disabled && 'opacity-50', className)}
    >
      {options.map((option) => (
        <ToggleGroup.Item
          key={option.value}
          value={option.value}
          disabled={option.disabled}
          className="relative flex min-w-(--co-segment-min-segment-width) flex-1 cursor-default items-center justify-center rounded-full px-3 text-[length:var(--co-segment-text-size)] font-medium text-label2 transition-colors duration-(--co-motion-effects-medium-duration) data-[state=on]:text-label1 disabled:text-label3"
        >
          {option.value === value ? (
            <motion.span
              layoutId={id}
              transition={spring(CoTokens.segment.move)}
              className="absolute inset-0 -z-10 rounded-full bg-[var(--co-segment-indicator)] shadow-[0_var(--co-segment-shadow-offset)_4px_var(--co-segment-shadow)]"
            />
          ) : null}
          <span className="truncate">{option.label}</span>
        </ToggleGroup.Item>
      ))}
    </ToggleGroup.Root>
  );
}

export type ChipProps = Omit<ComponentProps<'button'>, 'onChange'> & { selected?: boolean };

/** 筛选标签：选中态用 aria-pressed 表达。 */
export function Chip({ selected = false, className, children, onPointerDown, ...props }: ChipProps) {
  return (
    <button
      type="button"
      data-slot="chip"
      aria-pressed={selected}
      className={cn(
        'co-press inline-flex h-(--co-d-chip) min-w-(--co-chip-min-width) max-w-(--co-chip-max-width) shrink-0 cursor-default items-center justify-center gap-1 rounded-full bg-[var(--co-chip-bg)] px-3 text-label1 disabled:bg-[var(--co-chip-disabled-bg)] disabled:text-[var(--co-chip-disabled-text)]',
        'text-[length:var(--co-chip-text-size-large)] aria-pressed:bg-primary aria-pressed:text-on-primary',
        className,
      )}
      onPointerDown={(event) => {
        pressScaleHandler(event);
        onPointerDown?.(event);
      }}
      {...props}
    >
      <span className="truncate">{children}</span>
    </button>
  );
}

export function Slider({ className, label, ...props }: ComponentProps<typeof SliderPrimitive.Root> & { label: string }) {
  return (
    <SliderPrimitive.Root
      data-slot="slider"
      className={cn('group relative flex h-8 w-full touch-none items-center select-none data-[disabled]:opacity-50', className)}
      {...props}
    >
      <SliderPrimitive.Track className="relative h-(--co-seek-bar-track-height) w-full grow overflow-hidden rounded-full bg-[var(--co-seek-bar-track)] transition-[height] duration-(--co-seek-bar-track-spring-duration) ease-(--co-seek-bar-track-spring-ease) group-active:h-7">
        <SliderPrimitive.Range className="absolute h-full rounded-l-full bg-primary" />
      </SliderPrimitive.Track>
      <SliderPrimitive.Thumb
        aria-label={label}
        className="block size-(--co-seek-bar-track-height) rounded-full bg-primary p-1 after:block after:size-full after:rounded-full after:bg-[var(--co-seek-bar-thumb)] after:shadow-[0_2px_4px_var(--co-seek-bar-thumb-shadow)]"
      />
    </SliderPrimitive.Root>
  );
}
