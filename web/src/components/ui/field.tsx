import { Search, X } from 'lucide-react';
import { Label as LabelPrimitive } from 'radix-ui';
import { useEffect, useId, useRef, type ComponentProps, type ReactNode } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { useCoReducedMotion } from '@/lib/motion';
import { cn } from '@/lib/utils';
import { IconButton } from './button';
import { Icon } from './icon';

/** 搜索框的胶囊填充底。 */
const pill =
  'w-full bg-fill8 text-d-body text-label1 outline-offset-0 transition-colors duration-(--co-motion-effects-medium-duration) placeholder:text-label2 disabled:text-[var(--co-input-text-disabled)]';

/** 下划线输入框的文字：上方给上浮标签留位，左右不留白，文字起点与表单里其他行的标题一致。标签上浮后才显示占位文字。键盘焦点环沿用全局样式，圆角包住标签与文字。 */
const lineText =
  'peer block w-full rounded-m bg-transparent pt-(--co-d-field-top) pb-(--co-d-field-bottom) text-d-body text-label1 caret-primary placeholder:text-transparent focus:placeholder:text-label2 disabled:text-[var(--co-input-text-disabled)] aria-invalid:caret-error';

/** 框内标签（COUI 上浮提示，spec 05 §10）：空着时停在文字位置，聚焦或有内容时缩小上浮。 */
const lineLabel =
  'pointer-events-none absolute top-(--co-d-field-top) left-0 max-w-full truncate text-d-body text-label2 transition-[top,font-size,line-height,color] duration-(--co-input-hint-duration) ease-[cubic-bezier(0.3,0,0.1,1)] floated:top-(--co-d-field-label-top) floated:text-[length:var(--co-input-hint-float-size)] floated:leading-4 peer-aria-invalid:text-error peer-disabled:text-[var(--co-input-text-disabled)]';

export type FieldProps = { label: string; error?: string; hint?: ReactNode; className?: string };

export function useField({ error, hint }: Pick<FieldProps, 'error' | 'hint'>) {
  const id = useId();
  return { id, errorId: `${id}-error`, hintId: `${id}-hint`, describedBy: [error && `${id}-error`, hint && `${id}-hint`].filter(Boolean).join(' ') || undefined };
}

/**
 * 下划线（COUI Line 样式，spec 05 §10）：常态 1px 浅线；聚焦时主题色线从左向右展开，失焦时淡出；报错转为错误色。
 * 放在带 group 的控件外框里，由外框内的焦点、禁用和报错状态驱动。
 */
function FieldLine() {
  const line = 'pointer-events-none absolute inset-x-0 bottom-0 h-0 border-b';
  return (
    <>
      <span
        aria-hidden
        className={cn(
          line,
          'border-[var(--co-input-line)] transition-colors duration-(--co-input-error-color-duration) group-has-[:disabled]:border-[var(--co-input-line-disabled)] group-has-[[aria-invalid=true]]:border-error',
        )}
      />
      <span
        aria-hidden
        className={cn(
          line,
          'origin-left scale-x-0 border-b-(length:--co-d-field-focus) border-primary opacity-0 [transition:opacity_var(--co-input-focus-duration),scale_0s_var(--co-input-focus-duration)] group-focus-within:scale-x-100 group-focus-within:opacity-100 group-focus-within:[transition:scale_var(--co-input-focus-duration)_cubic-bezier(0,0,0.1,1)] group-has-[[aria-invalid=true]]:border-error',
        )}
      />
    </>
  );
}

/** 字段外框：下划线控件、错误与提示。出现或换了错误时控件横向抖动，内容与焦点保留。 */
export function FieldFrame({ ids, error, hint, children, className }: Omit<FieldProps, 'label'> & { ids: ReturnType<typeof useField>; children: ReactNode }) {
  const control = useRef<HTMLDivElement>(null);
  const reduced = useCoReducedMotion();
  useEffect(() => {
    if (!error || reduced) return;
    const { shakeAmplitude, shakeDuration } = CoTokens.input;
    control.current?.animate({ translate: [0, -shakeAmplitude, shakeAmplitude, -shakeAmplitude, shakeAmplitude, 0].map((x) => `${x}px`) }, { duration: shakeDuration, easing: 'ease-in-out' });
  }, [error, reduced]);
  return (
    <div data-slot="field" className={cn('flex w-full flex-col gap-1', className)}>
      <div ref={control} className="group relative">
        {children}
        <FieldLine />
      </div>
      {error ? (
        <p id={ids.errorId} role="alert" className="text-d-meta text-error">
          {error}
        </p>
      ) : null}
      {hint ? (
        <p id={ids.hintId} className="text-d-meta text-label2">
          {hint}
        </p>
      ) : null}
    </div>
  );
}

export type TextFieldProps = Omit<ComponentProps<'input'>, 'className'> & FieldProps;

/** 单行输入：下划线式，标签在框内，聚焦或有内容时上浮；错误文字与输入框程序化关联。 */
export function TextField({ label, error, hint, className, placeholder = ' ', ...props }: TextFieldProps) {
  const ids = useField({ error, hint });
  return (
    <FieldFrame ids={ids} error={error} hint={hint} className={className}>
      <input id={ids.id} placeholder={placeholder} aria-invalid={error ? true : undefined} aria-describedby={ids.describedBy} className={lineText} {...props} />
      <LabelPrimitive.Root htmlFor={ids.id} className={lineLabel}>
        {label}
      </LabelPrimitive.Root>
    </FieldFrame>
  );
}

export type TextAreaProps = Omit<ComponentProps<'textarea'>, 'className'> & FieldProps;

/** 多行输入：与单行同为下划线式，高度随内容增长，超过上限后在框内滚动。 */
export function TextArea({ label, error, hint, className, rows = 3, placeholder = ' ', ...props }: TextAreaProps) {
  const ids = useField({ error, hint });
  return (
    <FieldFrame ids={ids} error={error} hint={hint} className={className}>
      <textarea
        id={ids.id}
        rows={rows}
        placeholder={placeholder}
        aria-invalid={error ? true : undefined}
        aria-describedby={ids.describedBy}
        className={cn(lineText, 'field-sizing-content max-h-60 resize-none')}
        {...props}
      />
      <LabelPrimitive.Root htmlFor={ids.id} className={lineLabel}>
        {label}
      </LabelPrimitive.Root>
    </FieldFrame>
  );
}

export type SearchFieldProps = Omit<ComponentProps<'input'>, 'className' | 'value' | 'onChange' | 'type'> & {
  label: string;
  value: string;
  onValueChange: (value: string) => void;
  className?: string;
};

/** 搜索：胶囊填充底，有内容时出现清除，Esc 清空。 */
export function SearchField({ label, value, onValueChange, className, ...props }: SearchFieldProps) {
  const ref = useRef<HTMLInputElement>(null);
  return (
    <div role="search" data-slot="search-field" className={cn('relative flex items-center', className)}>
      <Icon as={Search} size="menu" className="pointer-events-none absolute left-3 text-label2" />
      <input
        ref={ref}
        type="search"
        enterKeyHint="search"
        aria-label={label}
        placeholder={props.placeholder ?? label}
        value={value}
        onChange={(event) => onValueChange(event.target.value)}
        onKeyDown={(event) => {
          if (event.key === 'Escape' && value && !event.nativeEvent.isComposing) {
            event.stopPropagation();
            onValueChange('');
          }
        }}
        className={cn(pill, 'h-(--co-d-input) rounded-full pr-11 pl-10 [&::-webkit-search-cancel-button]:hidden')}
        {...props}
      />
      {value ? (
        <IconButton
          label="清除"
          className="absolute right-0"
          onClick={() => {
            onValueChange('');
            ref.current?.focus();
          }}
        >
          <Icon as={X} size="inline" />
        </IconButton>
      ) : null}
    </div>
  );
}
