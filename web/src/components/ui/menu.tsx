import { Check, ChevronDown, type LucideIcon } from 'lucide-react';
import { ContextMenu as ContextPrimitive, DropdownMenu, Select as SelectPrimitive } from 'radix-ui';
import { AnimatePresence, motion, type TargetAndTransition } from 'motion/react';
import { useId, useRef, useState, type ReactElement, type ReactNode } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { useCoCollisionPadding } from '@/lib/floating';
import { coMotion, useCoTransition, useMediaQuery } from '@/lib/motion';
import { cn } from '@/lib/utils';
import { Icon } from './icon';

const F = CoTokens.floating;

export type MenuItem = {
  label: string;
  icon?: LucideIcon;
  shortcut?: string;
  checked?: boolean;
  /** 删除类动作：排在最后，标红。 */
  danger?: boolean;
  disabled?: boolean;
  onSelect: () => void;
};

/** 锚定浮层的外观；在锚点上方时从下往上滑出。 */
export const menuSurface =
  '[--co-menu-from:-1] data-[side=top]:[--co-menu-from:1] [translate:0_calc(var(--co-menu-t,0)*var(--co-menu-from)*6px)] co-float co-smooth z-50 max-h-(--radix-popper-available-height) min-w-[min(var(--co-d-menu-min),var(--radix-popper-available-width))] max-w-[min(var(--co-d-menu-max),var(--radix-popper-available-width))] overflow-y-auto overscroll-contain rounded-[var(--co-d-menu-radius)] py-(--co-popup-menu-list-padding-v)';
const row =
  'flex min-h-(--co-d-menu-item) cursor-default items-center gap-3 px-(--co-d-menu-pad) py-1 text-[length:var(--co-d-menu-text)] text-label1 outline-none select-none data-[disabled]:text-label3 data-[highlighted]:bg-hover active:bg-press';

function Row({ item }: { item: MenuItem }) {
  return (
    <>
      {item.icon ? <Icon as={item.icon} size="menu" /> : null}
      <span className="min-w-0 flex-1 truncate">{item.label}</span>
      {item.shortcut ? (
        <span aria-hidden className="text-d-meta text-label2">
          {item.shortcut}
        </span>
      ) : null}
      {item.checked ? <Icon as={Check} size="menu" className="text-primary" /> : null}
    </>
  );
}

/** 触控：照 COUI 从锚点一侧由 0 缩放展开（spec 04 §3）；键鼠：淡入并从控件一侧滑出几像素（DESIGN 第 16.4 节）。 */
export function useMenuMotion() {
  const { spring } = useCoTransition();
  const coarse = useMediaQuery('(pointer: coarse)');
  // --co-menu-t 从 1 到 0：位移方向由 Radix 写在元素上的 data-side 决定（见 menuSurface 的 translate）
  const hidden: TargetAndTransition = coarse ? { opacity: 0, scale: 0, '--co-menu-t': 0 } : { opacity: 0, scale: 1, '--co-menu-t': 1 };
  return {
    initial: hidden,
    animate: { opacity: 1, scale: 1, '--co-menu-t': 0, transition: { scale: spring(coMotion.menuIn), '--co-menu-t': spring(coMotion.menuIn), opacity: spring(coMotion.menuFadeIn) } },
    exit: { ...hidden, transition: { scale: spring(coMotion.menuOut), '--co-menu-t': spring(coMotion.menuOut), opacity: spring(coMotion.menuFadeOut) } },
    style: { transformOrigin: 'var(--radix-popper-transform-origin)' },
  };
}

export type MenuProps = { trigger: ReactElement; items: readonly MenuItem[]; align?: 'start' | 'center' | 'end'; label: string };

/** 弹出菜单：锚在控件上，距锚点 8，放不下翻转，从锚点一侧展开。 */
export function Menu({ trigger, items, align = 'end', label }: MenuProps) {
  const [open, setOpen] = useState(false);
  const anchor = useRef<HTMLSpanElement>(null);
  const padding = useCoCollisionPadding(anchor, open);
  const animation = useMenuMotion();
  return (
    <DropdownMenu.Root open={open} onOpenChange={setOpen}>
      <span ref={anchor} className="inline-flex">
        <DropdownMenu.Trigger asChild>{trigger}</DropdownMenu.Trigger>
      </span>
      <AnimatePresence>
        {open ? (
          <DropdownMenu.Portal forceMount>
            <DropdownMenu.Content asChild forceMount align={align} sideOffset={F.gap} collisionPadding={padding} sticky="always" hideWhenDetached aria-label={label}>
              <motion.div data-slot="menu" className={menuSurface} {...animation}>
                {items.map((item) => (
                  <DropdownMenu.Item key={item.label} disabled={item.disabled} onSelect={item.onSelect} className={cn(row, item.danger && 'text-error')}>
                    <Row item={item} />
                  </DropdownMenu.Item>
                ))}
              </motion.div>
            </DropdownMenu.Content>
          </DropdownMenu.Portal>
        ) : null}
      </AnimatePresence>
    </DropdownMenu.Root>
  );
}

/** 右键菜单：内容与“更多”菜单一致；每个动作都要有别的入口。 */
export function ContextMenu({ children, items, label }: { children: ReactElement; items: readonly MenuItem[]; label: string }) {
  const [open, setOpen] = useState(false);
  const animation = useMenuMotion();
  return (
    <ContextPrimitive.Root onOpenChange={setOpen}>
      <ContextPrimitive.Trigger asChild>{children}</ContextPrimitive.Trigger>
      <AnimatePresence>
        {open ? (
          <ContextPrimitive.Portal forceMount>
            <ContextPrimitive.Content asChild forceMount collisionPadding={F.marginDesktop} sticky="always" aria-label={label}>
              <motion.div data-slot="context-menu" className={menuSurface} {...animation}>
                {items.map((item) => (
                  <ContextPrimitive.Item key={item.label} disabled={item.disabled} onSelect={item.onSelect} className={cn(row, item.danger && 'text-error')}>
                    <Row item={item} />
                  </ContextPrimitive.Item>
                ))}
              </motion.div>
            </ContextPrimitive.Content>
          </ContextPrimitive.Portal>
        ) : null}
      </AnimatePresence>
    </ContextPrimitive.Root>
  );
}

export type SelectOption = { value: string; label: string; disabled?: boolean };

export type SelectProps = {
  label: string;
  value: string | undefined;
  onValueChange: (value: string) => void;
  options: readonly SelectOption[];
  placeholder?: string;
  disabled?: boolean;
  /** 错误原因：写在下拉框下方并与它关联，没有原因就不显示报错外观。 */
  error?: string;
  /** 表单里整行宽；默认宽度跟着当前值。 */
  block?: boolean;
  className?: string;
  children?: ReactNode;
};

/** 下拉框：宽度跟着当前值，列表照菜单画。 */
export function Select({ label, value, onValueChange, options, placeholder = '未选择', disabled, error, block, className }: SelectProps) {
  const [open, setOpen] = useState(false);
  const errorId = useId();
  const anchor = useRef<HTMLButtonElement>(null);
  const padding = useCoCollisionPadding(anchor, open);
  const control = (
    <SelectPrimitive.Root value={value} onValueChange={onValueChange} disabled={disabled} open={open} onOpenChange={setOpen}>
      <SelectPrimitive.Trigger
        ref={anchor}
        data-slot="select"
        aria-label={label}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        className={cn(
          'co-state inline-flex h-(--co-d-input) max-w-full cursor-default items-center justify-between gap-1 rounded-full bg-fill8 px-4 text-d-body text-label1 disabled:text-label3 data-[placeholder]:text-label2',
          error && 'bg-[color-mix(in_srgb,var(--co-color-error)_12%,transparent)]',
          block && 'w-full',
          className,
        )}
      >
        <span className="min-w-0 truncate">
          <SelectPrimitive.Value placeholder={placeholder} />
        </span>
        <SelectPrimitive.Icon asChild>
          <Icon as={ChevronDown} size="inline" className="text-label2" />
        </SelectPrimitive.Icon>
      </SelectPrimitive.Trigger>
      <SelectPrimitive.Portal>
        <SelectPrimitive.Content position="popper" sideOffset={F.gap} collisionPadding={padding} sticky="always" className={cn(menuSurface, block && 'w-[min(var(--radix-select-trigger-width),var(--radix-popper-available-width))] max-w-(--radix-popper-available-width)', 'starting:scale-90 starting:opacity-0 origin-(--radix-popper-transform-origin) transition-[scale,opacity] duration-(--co-popup-menu-enter-alpha-duration) ease-(--co-popup-menu-enter-alpha-ease)')}>
          <SelectPrimitive.Viewport>
            {options.map((option) => (
              <SelectPrimitive.Item key={option.value} value={option.value} disabled={option.disabled} className={cn(row, 'data-[state=checked]:text-primary-text')}>
                <span className="min-w-0 flex-1 truncate">
                  <SelectPrimitive.ItemText>{option.label}</SelectPrimitive.ItemText>
                </span>
                <SelectPrimitive.ItemIndicator>
                  <Icon as={Check} size="menu" />
                </SelectPrimitive.ItemIndicator>
              </SelectPrimitive.Item>
            ))}
          </SelectPrimitive.Viewport>
        </SelectPrimitive.Content>
      </SelectPrimitive.Portal>
    </SelectPrimitive.Root>
  );
  return (
    <div className={cn('inline-flex max-w-full flex-col gap-1', block ? 'w-full' : 'items-start')}>
      {control}
      {error ? (
        <p id={errorId} role="alert" className="text-d-meta text-error">
          {error}
        </p>
      ) : null}
    </div>
  );
}
