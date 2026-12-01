import { motion, useInView, useMotionTemplate, useMotionValue, useSpring } from 'motion/react';
import { useEffect, useRef, type ReactNode } from 'react';
import { coSpringPhysics } from '@/lib/coloros/runtime';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { coStagger, useCoReducedMotion, useCoTransition } from '@/lib/motion';
import { cn } from '@/lib/utils';

const S = CoTokens.showcase;

/** 首屏成组进场：模糊淡入加 8px 上移，只播一次。内容先以可读状态渲染，脚本就绪后才播放。 */
export function BlurFade({ index = 0, children, className }: { index?: number; children: ReactNode; className?: string }) {
  const { curve, reduced } = useCoTransition();
  return (
    <motion.div
      data-slot="blur-fade"
      className={className}
      initial={reduced ? false : { opacity: 0, y: S.enterOffset, filter: `blur(${S.enterBlur}px)` }}
      animate={{ opacity: 1, y: 0, filter: 'blur(0px)' }}
      transition={{ ...curve(CoTokens.motion.easing.move, S.enter), delay: reduced ? 0 : coStagger(index) }}
    >
      {children}
    </motion.div>
  );
}

/** 数字滚动：进入可视区时从 from 到 value 走一次。读屏只读最终值。 */
export function NumberTicker({ value, from = 0, format = (n) => Math.round(n).toLocaleString('zh-CN'), className }: { value: number; from?: number; format?: (n: number) => string; className?: string }) {
  const ref = useRef<HTMLSpanElement>(null);
  const reduced = useCoReducedMotion();
  const target = useMotionValue(reduced ? value : from);
  const spring = useSpring(target, coSpringPhysics(S.number));
  const seen = useInView(ref, { once: true });
  useEffect(() => {
    if (!seen) return;
    if (reduced) spring.jump(value);
    target.set(value);
  }, [seen, reduced, spring, target, value]);
  useEffect(() => spring.on('change', (n) => ref.current && (ref.current.textContent = format(n))), [spring, format]);
  return (
    <span data-slot="number-ticker" className={cn('inline-block tabular-nums', className)}>
      <span ref={ref} aria-hidden>
        {format(reduced ? value : from)}
      </span>
      <span className="sr-only">{format(value)}</span>
    </span>
  );
}

/** 边框流光：沿卡片边走一圈后停住，颜色取主题色。一屏最多一处，且当屏不再有别的主题色焦点。 */
export function BorderBeam({ className }: { className?: string }) {
  const reduced = useCoReducedMotion();
  if (reduced) return null;
  return (
    <div
      aria-hidden
      data-slot="border-beam"
      className={cn(
        'pointer-events-none absolute inset-0 rounded-[inherit] border-(length:--co-showcase-beam-width) border-transparent mask-[linear-gradient(transparent,transparent),linear-gradient(#000,#000)] mask-intersect [mask-clip:padding-box,border-box]',
        className,
      )}
    >
      <motion.div
        className="absolute aspect-square w-(--co-showcase-beam-length) bg-linear-to-l from-primary to-transparent"
        style={{ offsetPath: `rect(0 auto auto 0 round ${S.beamLength}px)` }}
        initial={{ offsetDistance: '0%', opacity: 1 }}
        animate={{ offsetDistance: '100%', opacity: [1, 1, 0] }}
        transition={{ duration: S.beam / 1000, ease: 'linear', opacity: { duration: S.beam / 1000, times: [0, 0.85, 1] } }}
      />
    </div>
  );
}

/** 展示卡片：指针靠近时边缘出现一小片主题色光，只在可悬停的指针上生效。 */
export function SpotlightCard({ children, className, beam = false }: { children: ReactNode; className?: string; beam?: boolean }) {
  const x = useMotionValue(0);
  const y = useMotionValue(0);
  const background = useMotionTemplate`radial-gradient(${S.glowRadius}px circle at ${x}px ${y}px, color-mix(in srgb, var(--co-color-primary) ${S.glowAlpha * 100}%, transparent), transparent 70%)`;
  return (
    <div
      data-slot="spotlight-card"
      className={cn('group/spot co-smooth relative isolate overflow-hidden rounded-[var(--co-d-card-radius)] bg-card p-6', className)}
      onPointerMove={(event) => {
        const box = event.currentTarget.getBoundingClientRect();
        x.set(event.clientX - box.left);
        y.set(event.clientY - box.top);
      }}
    >
      <motion.div
        aria-hidden
        className="pointer-events-none absolute inset-0 -z-10 opacity-0 transition-opacity duration-(--co-motion-effects-medium-duration) ease-effects-medium [@media(hover:hover)_and_(pointer:fine)]:group-hover/spot:opacity-100"
        style={{ background }}
      />
      {beam ? <BorderBeam /> : null}
      {children}
    </div>
  );
}
