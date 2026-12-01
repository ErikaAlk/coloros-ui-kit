import { Search, X } from 'lucide-react';
import { Label as LabelPrimitive } from 'radix-ui';
import { useId, useRef, type ComponentProps, type ReactNode } from 'react';
import { cn } from '@/lib/utils';
import { IconButton } from './button';
import { Icon } from './icon';

const box =
  'w-full bg-fill8 text-d-body text-label1 outline-offset-0 transition-colors duration-(--co-motion-effects-medium-duration) placeholder:text-label2 disabled:text-[var(--co-input-text-disabled)] aria-invalid:bg-[color-mix(in_srgb,var(--co-color-error)_12%,transparent)]';

type FieldProps = { label: string; error?: string; hint?: ReactNode; className?: string };

function useField({ error, hint }: Pick<FieldProps, 'error' | 'hint'>) {
  const id = useId();
  return { id, errorId: `${id}-error`, hintId: `${id}-hint`, describedBy: [error && `${id}-error`, hint && `${id}-hint`].filter(Boolean).join(' ') || undefined };
}

function FieldFrame({ ids, label, error, hint, children, className }: FieldProps & { ids: ReturnType<typeof useField>; children: ReactNode }) {
  return (
    <div data-slot="field" className={cn('flex w-full flex-col gap-1', className)}>
      <LabelPrimitive.Root htmlFor={ids.id} className="px-1 text-pc-label text-label2">
        {label}
      </LabelPrimitive.Root>
      <div key={error} className={cn(error && 'animate-[co-shake_var(--co-input-shake-duration)_ease-in-out]')}>
        {children}
      </div>
      {error ? (
        <p id={ids.errorId} role="alert" className="px-1 text-d-meta text-error">
          {error}
        </p>
      ) : null}
      {hint ? (
        <p id={ids.hintId} className="px-1 text-d-meta text-label2">
          {hint}
        </p>
      ) : null}
    </div>
  );
}

export type TextFieldProps = Omit<ComponentProps<'input'>, 'className'> & FieldProps;

/** 单行输入：胶囊填充底，不描边；错误文字与输入框程序化关联。 */
export function TextField({ label, error, hint, className, ...props }: TextFieldProps) {
  const ids = useField({ error, hint });
  return (
    <FieldFrame ids={ids} label={label} error={error} hint={hint} className={className}>
      <input id={ids.id} aria-invalid={error ? true : undefined} aria-describedby={ids.describedBy} className={cn(box, 'h-(--co-d-input) rounded-full px-4')} {...props} />
    </FieldFrame>
  );
}

export type TextAreaProps = Omit<ComponentProps<'textarea'>, 'className'> & FieldProps;

export function TextArea({ label, error, hint, className, rows = 3, ...props }: TextAreaProps) {
  const ids = useField({ error, hint });
  return (
    <FieldFrame ids={ids} label={label} error={error} hint={hint} className={className}>
      <textarea
        id={ids.id}
        rows={rows}
        aria-invalid={error ? true : undefined}
        aria-describedby={ids.describedBy}
        className={cn(box, 'field-sizing-content max-h-60 resize-none rounded-[var(--co-desktop-textarea-radius)] px-4 py-2')}
        {...props}
      />
    </FieldFrame>
  );
}

export type SearchFieldProps = Omit<ComponentProps<'input'>, 'className' | 'value' | 'onChange' | 'type'> & {
  label: string;
  value: string;
  onValueChange: (value: string) => void;
  className?: string;
};

/** 搜索：有内容时出现清除，Esc 清空。 */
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
        className={cn(box, 'h-(--co-d-input) rounded-full pr-11 pl-10 [&::-webkit-search-cancel-button]:hidden')}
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
