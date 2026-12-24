import { useLayoutEffect, useState, type RefObject } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';

const L = CoTokens.layout;

/** 窗口分级：紧凑 < 600 ≤ 中等 < 840 ≤ 展开；宽屏 ≥ 1600 才常驻属性区。 */
export type CoWindowClass = 'compact' | 'medium' | 'expanded' | 'wide';

export function coWindowClass(width: number): CoWindowClass {
  if (width >= L.wide) return 'wide';
  if (width >= L.expanded) return 'expanded';
  return width >= L.medium ? 'medium' : 'compact';
}

/** 列表-详情的主栏宽：clamp(0.4 × 总宽, 280, 412)（COUIListDetailView）。 */
export function coListPaneWidth(total: number): number {
  const A = CoTokens.adaptive;
  return Math.min(A.listMax, Math.max(A.listMin, total * A.listRatio));
}

/** 按容器实际宽度判断分级；不传容器时按窗口客户区。 */
export function useCoWindowClass(container?: RefObject<HTMLElement | null>): { width: number; windowClass: CoWindowClass } {
  // 服务端渲染与水合时宽度记为 0（紧凑），挂载后在绘制前换成实际宽度
  const [width, setWidth] = useState(0);
  useLayoutEffect(() => {
    const el = container?.current ?? document.documentElement;
    const observer = new ResizeObserver(() => setWidth(el.clientWidth));
    observer.observe(el);
    setWidth(el.clientWidth);
    return () => observer.disconnect();
  }, [container]);
  return { width, windowClass: coWindowClass(width) };
}
