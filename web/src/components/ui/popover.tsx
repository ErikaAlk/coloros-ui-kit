import {
  FloatingArrow,
  FloatingDelayGroup,
  FloatingFocusManager,
  FloatingPortal,
  autoUpdate,
  safePolygon,
  useClick,
  useDelayGroup,
  useDismiss,
  useFloating,
  useFocus,
  useHover,
  useInteractions,
  useMergeRefs,
  useRole,
  type Placement,
} from '@floating-ui/react';
import { AnimatePresence, motion } from 'motion/react';
import { cloneElement, useRef, useState, type ReactElement, type ReactNode, type Ref } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { coFloatingMiddleware, coTransformOrigin, useCoCollisionPadding } from '@/lib/floating';
import { coMotion, useCoTransition } from '@/lib/motion';

const T = CoTokens.toolTip;
const tooltipDelay = { open: CoTokens.desktop.tooltipDelay, close: CoTokens.motion.duration.moment };

type Trigger = ReactElement<Record<string, unknown> & { ref?: Ref<Element> }>;

export type PopoverProps = {
  trigger: Trigger;
  /** 读屏名称。 */
  label: string;
  placement?: Placement;
  open?: boolean;
  onOpenChange?: (open: boolean) => void;
  arrow?: boolean;
  children: ReactNode;
};

/** 气泡（COUIToolTips，spec 04 §5）：Floating UI 定位，箭头指向锚点中心，以箭头为轴心由 0 缩放展开；锚点滚出可视区时隐藏。 */
export function Popover({ trigger, label, placement = 'bottom', open: controlled, onOpenChange, arrow = true, children }: PopoverProps) {
  const [inner, setInner] = useState(false);
  const open = controlled ?? inner;
  const anchor = useRef<Element | null>(null);
  const tip = useRef<SVGSVGElement>(null);
  const padding = useCoCollisionPadding(anchor, open);
  const { spring } = useCoTransition();
  const { refs, floatingStyles, context, middlewareData, placement: placed } = useFloating({
    open,
    onOpenChange: (next) => {
      setInner(next);
      onOpenChange?.(next);
    },
    placement,
    whileElementsMounted: autoUpdate,
    middleware: coFloatingMiddleware({ padding, gap: CoTokens.floating.gap + (arrow ? T.arrowHeight : 0), arrow: arrow ? tip : undefined }),
  });
  const { getReferenceProps, getFloatingProps } = useInteractions([useClick(context), useDismiss(context), useRole(context, { role: 'dialog' })]);
  const ref = useMergeRefs([refs.setReference, anchor, trigger.props.ref ?? null]);
  return (
    <>
      {cloneElement(trigger, { ...getReferenceProps(trigger.props), ref })}
      <FloatingPortal>
        <AnimatePresence>
          {open ? (
            <FloatingFocusManager context={context} modal={false}>
              <div
                ref={refs.setFloating}
                aria-label={label}
                className="z-50 outline-none"
                style={{ ...floatingStyles, visibility: middlewareData.hide?.referenceHidden ? 'hidden' : 'visible' }}
                {...getFloatingProps()}
              >
                <motion.div
                  data-slot="popover"
                  className="co-smooth max-h-[inherit] overflow-y-auto overscroll-contain rounded-[var(--co-tool-tip-radius)] bg-surface-top p-(--co-tool-tip-padding) text-d-body text-label1 shadow-floating"
                  style={{ transformOrigin: coTransformOrigin(placed, middlewareData.arrow) }}
                  initial={{ opacity: 0, scale: 0 }}
                  animate={{ opacity: 1, scale: 1, transition: { scale: spring(coMotion.tipIn), opacity: spring(coMotion.tipFade) } }}
                  exit={{ opacity: 0, scale: 0, transition: { duration: CoTokens.toolTip.exitDuration / 1000, ease: [...CoTokens.motion.easing.standard] } }}
                >
                  {children}
                </motion.div>
                {arrow ? <FloatingArrow ref={tip} context={context} width={T.arrowWidth} height={T.arrowHeight} tipRadius={T.arrowTipRadius} className="fill-surface-top" /> : null}
              </div>
            </FloatingFocusManager>
          ) : null}
        </AnimatePresence>
      </FloatingPortal>
    </>
  );
}

/** 一组工具提示共用延迟：第一条等 500ms，之后 300ms 内移到相邻控件直接出现。 */
export function TooltipGroup({ children }: { children: ReactNode }) {
  return (
    <FloatingDelayGroup delay={tooltipDelay} timeoutMs={CoTokens.desktop.tooltipSkip}>
      {children}
    </FloatingDelayGroup>
  );
}

export type TooltipProps = { label: string; shortcut?: string; placement?: Placement; children: Trigger };

/** 工具提示：只写名称与快捷键；触控不显示。 */
export function Tooltip({ label, shortcut, placement = 'bottom', children }: TooltipProps) {
  const [open, setOpen] = useState(false);
  const anchor = useRef<Element | null>(null);
  const padding = useCoCollisionPadding(anchor, open);
  const { curve } = useCoTransition();
  const { refs, floatingStyles, context, middlewareData, placement: placed } = useFloating({
    open,
    onOpenChange: setOpen,
    placement,
    whileElementsMounted: autoUpdate,
    middleware: coFloatingMiddleware({ padding, gap: 6 }),
  });
  const { delay, isInstantPhase } = useDelayGroup(context);
  const { getReferenceProps, getFloatingProps } = useInteractions([
    useHover(context, { mouseOnly: true, move: false, delay: delay || tooltipDelay, handleClose: safePolygon() }),
    useFocus(context, { visibleOnly: true }),
    useDismiss(context),
    useRole(context, { role: 'tooltip' }),
  ]);
  const ref = useMergeRefs([refs.setReference, anchor, children.props.ref ?? null]);
  const fade = curve(CoTokens.motion.easing.standard, isInstantPhase ? 0 : CoTokens.motion.duration.moment);
  return (
    <>
      {cloneElement(children, { ...getReferenceProps(children.props), ref })}
      <FloatingPortal>
        <AnimatePresence>
          {open ? (
            <div ref={refs.setFloating} className="pointer-events-none z-50" style={{ ...floatingStyles, visibility: middlewareData.hide?.referenceHidden ? 'hidden' : 'visible' }} {...getFloatingProps()}>
              <motion.div
                data-slot="tooltip"
                className="co-float flex items-center gap-2 rounded-s px-2 py-1 text-pc-meta whitespace-nowrap"
                style={{ transformOrigin: coTransformOrigin(placed) }}
                initial={{ opacity: 0, scale: 0.97 }}
                animate={{ opacity: 1, scale: 1 }}
                exit={{ opacity: 0 }}
                transition={fade}
              >
                {label}
                {shortcut ? <kbd className="font-[inherit] text-label2">{shortcut}</kbd> : null}
              </motion.div>
            </div>
          ) : null}
        </AnimatePresence>
      </FloatingPortal>
    </>
  );
}
