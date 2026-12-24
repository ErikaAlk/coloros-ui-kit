import { useRef } from 'react';

/** 弹层由外部状态打开时，记住打开前的焦点，关闭后还回去。 */
export function useReturnFocus() {
  const before = useRef<HTMLElement | null>(null);
  return {
    remember: () => {
      before.current = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    },
    restore: (event: Event) => {
      event.preventDefault();
      before.current?.focus();
    },
  };
}
