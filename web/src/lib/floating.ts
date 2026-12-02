import { arrow, flip, hide, offset, shift, limitShift, size, type Middleware, type Placement, type Padding } from '@floating-ui/react';
import { useEffect, useState, type RefObject } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';

const F = CoTokens.floating;

export type CoInsets = { top: number; right: number; bottom: number; left: number };

/** 视口边缘留白：触控用 COUI 原值，键鼠用 marginDesktop。 */
export function coScreenMargin(coarse: boolean): CoInsets {
  return coarse
    ? { top: F.marginTop, right: F.marginSide, bottom: F.marginBottom, left: F.marginSide }
    : { top: F.marginDesktop, right: F.marginDesktop, bottom: F.marginDesktop, left: F.marginDesktop };
}

type Segment = { left: number; top: number; right: number; bottom: number };

function viewportSegments(): Segment[] {
  const viewport = (window as Window & { viewport?: { segments?: DOMRect[] } }).viewport;
  return [...(viewport?.segments ?? [])];
}

/** 折叠屏分成两个区域时，把锚点所在区域以外的部分并入留白，浮层不跨铰链。 */
export function coSegmentMargin(anchor: Segment, segments: readonly Segment[], viewport: { width: number; height: number }, margin: CoInsets): CoInsets {
  if (segments.length < 2) return margin;
  const cx = (anchor.left + anchor.right) / 2;
  const cy = (anchor.top + anchor.bottom) / 2;
  const home = segments.find((s) => cx >= s.left && cx <= s.right && cy >= s.top && cy <= s.bottom);
  if (!home) return margin;
  const edge = (distance: number, base: number) => (distance > 0 ? distance + F.hingeGap : base);
  return {
    top: edge(home.top, margin.top),
    left: edge(home.left, margin.left),
    right: edge(viewport.width - home.right, margin.right),
    bottom: edge(viewport.height - home.bottom, margin.bottom),
  };
}

/** 打开期间的碰撞留白：随窗口尺寸、折叠姿态和指针类型更新。 */
export function useCoCollisionPadding(anchor: RefObject<Element | null>, open: boolean): CoInsets {
  const [padding, setPadding] = useState<CoInsets>(() => coScreenMargin(false));
  useEffect(() => {
    if (!open) return;
    const coarse = window.matchMedia('(pointer: coarse)');
    const update = () => {
      const margin = coScreenMargin(coarse.matches);
      const el = anchor.current;
      setPadding(el ? coSegmentMargin(el.getBoundingClientRect(), viewportSegments(), { width: window.innerWidth, height: window.innerHeight }, margin) : margin);
    };
    update();
    window.addEventListener('resize', update);
    coarse.addEventListener('change', update);
    return () => {
      window.removeEventListener('resize', update);
      coarse.removeEventListener('change', update);
    };
  }, [anchor, open]);
  return padding;
}

/** 统一的定位顺序：间距 → 翻转 → 平移 → 限高 → 箭头 → 隐藏（spec 12 §2）。 */
export function coFloatingMiddleware(options: { padding: Padding; gap?: number; arrow?: RefObject<Element | null>; matchWidth?: boolean }): Middleware[] {
  const { padding, gap = F.gap, matchWidth = false } = options;
  return [
    offset(gap),
    flip({ padding, fallbackAxisSideDirection: 'none' }),
    shift({ padding, limiter: limitShift({ offset: F.keepOverlap }) }),
    // 可用区优先：锚点落在留白里时，保持重叠会把浮层带出可用区，再推回一次
    shift({ padding }),
    size({
      padding,
      apply({ availableHeight, availableWidth, rects, elements }) {
        Object.assign(elements.floating.style, {
          maxHeight: `${Math.max(0, availableHeight)}px`,
          maxWidth: `${Math.max(0, availableWidth)}px`,
          ...(matchWidth ? { width: `${rects.reference.width}px` } : {}),
        });
      },
    }),
    ...(options.arrow ? [arrow({ element: options.arrow, padding: F.arrowPadding })] : []),
    hide({ padding }),
  ];
}

/** 浮层从锚点一侧展开：按最终方位给出缩放原点。 */
export function coTransformOrigin(placement: Placement, arrowOffset?: { x?: number; y?: number }): string {
  const [side, align] = placement.split('-') as [string, string | undefined];
  const cross = align === 'start' ? '0%' : align === 'end' ? '100%' : '50%';
  const x = arrowOffset?.x != null ? `${arrowOffset.x}px` : cross;
  const y = arrowOffset?.y != null ? `${arrowOffset.y}px` : cross;
  if (side === 'top') return `${x} 100%`;
  if (side === 'bottom') return `${x} 0%`;
  return side === 'left' ? `100% ${y}` : `0% ${y}`;
}
