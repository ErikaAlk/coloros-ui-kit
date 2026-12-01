import { useCallback, useSyncExternalStore } from 'react';
import type { Transition } from 'motion/react';
import { coSpringPhysics, type CoCurve, type CoSpring } from '@/lib/coloros/runtime';
import { CoTokens } from '@/lib/coloros/tokens.g';

const M = CoTokens.motion;

const reducedQuery = '(prefers-reduced-motion: reduce)';

export function useMediaQuery(query: string): boolean {
  const subscribe = useCallback(
    (notify: () => void) => {
      const media = window.matchMedia(query);
      media.addEventListener('change', notify);
      return () => media.removeEventListener('change', notify);
    },
    [query],
  );
  return useSyncExternalStore(subscribe, () => window.matchMedia(query).matches, () => false);
}

/** 系统要求减少动态效果。 */
export function useCoReducedMotion(): boolean {
  return useMediaQuery(reducedQuery);
}

export function springOptions(spring: CoSpring) {
  const { stiffness, damping, mass } = coSpringPhysics(spring);
  return { stiffness, damping, mass };
}

export function coSpringTransition(spring: CoSpring): Transition {
  return { type: 'spring', ...springOptions(spring) };
}

export function coCurveTransition(curve: CoCurve, ms: number): Transition {
  return { type: 'tween', ease: [...curve], duration: ms / 1000 };
}

/** 减少动态效果时直接到位（spec 07 §7.5）。 */
export const coInstant: Transition = { duration: 0 };

/** 各场景的进出场参数（spec 12 §1.4）。数值全部来自 token。 */
export const coMotion = {
  pressIn: CoTokens.touchMotion.candyPress,
  pressOut: CoTokens.touchMotion.candyRelease,
  state: M.effects.medium,
  menuIn: CoTokens.popupMenu.enterScale,
  menuOut: CoTokens.popupMenu.exitScale,
  menuFadeIn: CoTokens.popupMenu.enterAlpha,
  menuFadeOut: CoTokens.popupMenu.exitAlpha,
  tipIn: CoTokens.toolTip.enterScale,
  tipFade: CoTokens.toolTip.enterAlpha,
  panelSettle: CoTokens.panel.settle,
  layout: M.spatial.medium,
  list: M.effects.medium,
  snackIn: CoTokens.snackBar.enter,
  snackOut: CoTokens.snackBar.exit,
} as const;

/** 面板进出场弹簧：响应时间随面板高度占比插值（spec 04 §2）。 */
export function coPanelSpring(ratio: number, entering: boolean): CoSpring {
  const P = CoTokens.panel;
  const r = Math.min(1, Math.max(0, ratio));
  const [min, max] = entering ? [P.enterResponseMin, P.enterResponseMax] : [P.exitResponseMin, P.exitResponseMax];
  return { bounce: 0, response: min + (max - min) * r };
}

/** 成组进场的延迟（秒）：前 limit 项错开，其余与最后一项同时出现。 */
export function coStagger(index: number): number {
  return (Math.min(index, M.stagger.limit - 1) * M.stagger.step) / 1000;
}

/** 松手落点：按滚动减速推算，用来选吸附目标。 */
export function coProject(position: number, velocity: number, decay: number = M.gesture.projection): number {
  return position + ((velocity / 1000) * decay) / (1 - decay);
}

/** 越界阻力：t(d) = M·(1 − 1/(1 + c·d/M))，与 COUI 橡皮筋同一公式。 */
export function coRubber(distance: number, coefficient: number = M.gesture.rubber, max: number = M.gesture.rubberMax): number {
  const d = Math.abs(distance);
  return Math.sign(distance) * max * (1 - 1 / (1 + (coefficient * d) / max));
}

/** 按压缩放目标（spec 08 §2）。宽高为 CSS 像素。 */
export function coPressScale(width: number, height: number): number {
  const T = CoTokens.touchMotion;
  const curve = (x: number) => 3 * x ** (2 / 3) - 2 * x;
  const unit = (value: number, min: number, max: number) => Math.min(1, Math.max(0, (value - min) / (max - min)));
  const area = T.pressScaleMin + (T.pressScaleMax - T.pressScaleMin) * curve(unit(width * height, T.pressAreaMin ** 2, T.pressAreaMax ** 2));
  const aspect = Math.max(width, height) / Math.min(width, height);
  if (aspect <= T.pressAspectMin) return area;
  const long = T.pressScaleMin + (T.pressAspectScaleMax - T.pressScaleMin) * curve(unit(aspect, T.pressAspectMin, T.pressAspectMax));
  return (area + long) / 2;
}

/** 返回按减少动态效果切换的过渡函数。 */
export function useCoTransition() {
  const reduced = useCoReducedMotion();
  return {
    reduced,
    spring: (spring: CoSpring): Transition => (reduced ? coInstant : coSpringTransition(spring)),
    curve: (curve: CoCurve, ms: number): Transition => (reduced ? coInstant : coCurveTransition(curve, ms)),
  };
}

/** 在 pointerdown 时按控件尺寸写入按压目标，配合 co-press 工具类。 */
export function pressScaleHandler(event: { currentTarget: HTMLElement }) {
  const el = event.currentTarget;
  el.style.setProperty('--co-press', coPressScale(el.offsetWidth, el.offsetHeight).toFixed(4));
}
