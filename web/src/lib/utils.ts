import { clsx, type ClassValue } from 'clsx';
import { extendTailwindMerge } from 'tailwind-merge';
import { CoTokens } from '@/lib/coloros/tokens.g';

const kebab = (name: string) => name.replace(/([a-z0-9])([A-Z])|([A-Z])(?=[A-Z][a-z])/g, (_, a, b, c) => (c ? `${c}-` : `${a}-${b}`)).toLowerCase();

/** 字阶类名（text-body-m、text-pc-body）要登记给 tailwind-merge，否则会被当成文字颜色合并掉。 */
const fontSizes = [
  ...Object.keys(CoTokens.type).map(kebab),
  ...Object.entries(CoTokens.desktop).filter(([, value]) => typeof value === 'object').map(([key]) => `pc-${kebab(key)}`),
  'd-title', 'd-body', 'd-meta', 'd-page-title',
];

const merge = extendTailwindMerge({
  extend: { classGroups: { 'font-size': [{ text: fontSizes }] } },
});

export function cn(...inputs: ClassValue[]) {
  return merge(clsx(inputs));
}
