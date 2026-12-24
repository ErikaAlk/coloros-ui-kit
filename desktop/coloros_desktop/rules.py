from dataclasses import dataclass
from enum import Enum

from .tokens_g import CoTokens

# 四端共用的纯规则（spec 12），与 Compose、Flutter、网页按 spec/fixtures/cross-platform.json 核对。长度为 Qt 逻辑像素。

F = CoTokens.floating
D = CoTokens.drag
T = CoTokens.toast
L = CoTokens.layout


class Side(Enum):
    TOP = "top"
    BOTTOM = "bottom"
    LEFT = "left"
    RIGHT = "right"


class Align(Enum):
    START = "start"
    CENTER = "center"
    END = "end"


@dataclass(frozen=True)
class Rect:
    left: float
    top: float
    right: float
    bottom: float

    @property
    def width(self) -> float:
        return self.right - self.left

    @property
    def height(self) -> float:
        return self.bottom - self.top

    @property
    def cx(self) -> float:
        return (self.left + self.right) / 2

    @property
    def cy(self) -> float:
        return (self.top + self.bottom) / 2


@dataclass(frozen=True)
class Placement:
    x: float
    y: float
    side: Side
    max_height: float
    arrow: float
    max_width: float
    # 没有可用空间时为 True，浮层不显示
    hidden: bool


_OPPOSITE = {Side.TOP: Side.BOTTOM, Side.BOTTOM: Side.TOP, Side.LEFT: Side.RIGHT, Side.RIGHT: Side.LEFT}


def place(anchor: Rect, width: float, height: float, bounds: Rect, side: Side = Side.BOTTOM, align: Align = Align.CENTER,
          gap: float = F.gap, keep_overlap: float = F.keepOverlap,
          arrow_padding: float = F.arrowPadding, arrow_half: float = CoTokens.toolTip.arrowWidth / 2) -> Placement:
    """锚定浮层定位：间距 → 翻转 → 平移 → 限高 → 箭头，可用区优先。"""
    vertical = side in (Side.TOP, Side.BOTTOM)

    def space(s: Side) -> float:
        return {
            Side.TOP: anchor.top - gap - bounds.top,
            Side.BOTTOM: bounds.bottom - anchor.bottom - gap,
            Side.LEFT: anchor.left - gap - bounds.left,
            Side.RIGHT: bounds.right - anchor.right - gap,
        }[s]

    opposite = _OPPOSITE[side]
    need = height if vertical else width
    if need <= space(side):
        placed = side
    elif need <= space(opposite):
        placed = opposite
    else:
        placed = side if space(side) >= space(opposite) else opposite
    # 限高、限宽：主轴取所在一侧的空间（键盘压矮时同样缩小），交叉轴取可用区；可用区被占满时为 0
    area_w, area_h = max(bounds.width, 0), max(bounds.height, 0)
    max_height = min(max(space(placed), 0), area_h) if vertical else area_h
    max_width = area_w if vertical else min(max(space(placed), 0), area_w)
    w = min(width, max_width)
    h = min(height, max_height)

    def inside(value: float, size: float, low: float, high: float) -> float:
        # 可用区优先：推回 [low, high] 之内
        return min(max(value, low), max(low, high - size))

    def cross(start: float, end: float, size: float, low: float, high: float) -> float:
        wanted = {Align.START: start, Align.CENTER: (start + end - size) / 2, Align.END: end - size}[align]
        # 平移后与锚点保持重叠，锚点或浮层太小时重叠其中较小的整段；锚点落在可用区外时以可用区为准
        keep = max(min(keep_overlap, end - start, size), 0)
        return inside(min(max(inside(wanted, size, low, high), start + keep - size), end - keep), size, low, high)

    if vertical:
        x = cross(anchor.left, anchor.right, w, bounds.left, bounds.right)
        y = inside(anchor.bottom + gap if placed == Side.BOTTOM else anchor.top - gap - h, h, bounds.top, bounds.bottom)
        center, length = anchor.cx - x, w
    else:
        y = cross(anchor.top, anchor.bottom, h, bounds.top, bounds.bottom)
        x = inside(anchor.right + gap if placed == Side.RIGHT else anchor.left - gap - w, w, bounds.left, bounds.right)
        center, length = anchor.cy - y, h
    inset = arrow_padding + arrow_half
    arrow = length / 2 if length < inset * 2 else min(max(center, inset), length - inset)
    return Placement(x, y, placed, max_height, arrow, max_width, max_width <= 0 or max_height <= 0)


def bounds(window: Rect, anchor: Rect, margin: tuple[float, float, float, float], hinge: Rect | None = None, hinge_gap: float = F.hingeGap) -> Rect:
    """可用区域：窗口扣掉边缘留白（左、上、右、下）；有铰链时只留锚点所在的一半。占满时宽或高为 0，不会颠倒。"""
    area = Rect(window.left + margin[0], window.top + margin[1], window.right - margin[2], window.bottom - margin[3])
    if hinge is None:
        half = area
    elif hinge.height >= hinge.width:
        if anchor.cx <= hinge.cx:
            half = Rect(area.left, area.top, min(area.right, hinge.left - hinge_gap), area.bottom)
        else:
            half = Rect(max(area.left, hinge.right + hinge_gap), area.top, area.right, area.bottom)
    elif anchor.cy <= hinge.cy:
        half = Rect(area.left, area.top, area.right, min(area.bottom, hinge.top - hinge_gap))
    else:
        half = Rect(area.left, max(area.top, hinge.bottom + hinge_gap), area.right, area.bottom)
    return Rect(half.left, half.top, max(half.left, half.right), max(half.top, half.bottom))


@dataclass(frozen=True)
class ToastSlot:
    offset: float
    scale: float
    alpha: float


def toast_slots(heights: list[float], expanded: bool) -> list[ToastSlot]:
    """轻提示堆叠：从最前一条排起。"""
    out = []
    for i in range(len(heights)):
        depth = min(i, T.visible - 1)
        alpha = 1.0 if i < T.visible else 0.0
        if expanded:
            out.append(ToastSlot(-(sum(heights[:depth]) + T.gap * depth), 1.0, alpha))
        else:
            out.append(ToastSlot(-T.peek * depth, 1 - T.scaleStep * depth, alpha))
    return out


def toast_dismisses(offset: float, velocity: float) -> bool:
    """松手是否关闭：滑过距离，或朝滑动方向的速度达到阈值。"""
    return abs(offset) >= T.swipeDistance or (velocity * offset > 0 and abs(velocity) >= T.swipeVelocity)


def auto_scroll_speed(position: float, extent: float) -> float:
    """拖到边缘时的滚动速度（每秒）。"""
    edge = D.edge
    if position < edge:
        return -D.scrollMax * min(1.0, (edge - position) / edge)
    if position > extent - edge:
        return D.scrollMax * min(1.0, (position - extent + edge) / edge)
    return 0.0


def reorder_target(heights: list[float], start: int, offset: float) -> int:
    """拖动项移到了第几位：中线越过某一项的中线就换到那一位。"""
    tops = [0.0]
    for h in heights:
        tops.append(tops[-1] + h)
    center = tops[start] + heights[start] / 2 + offset
    target = start
    if offset > 0:
        while target < len(heights) - 1 and center > tops[target + 1] + heights[target + 1] / 2:
            target += 1
    else:
        while target > 0 and center < tops[target - 1] + heights[target - 1] / 2:
            target -= 1
    return target


def window_class(width: float) -> str:
    """窗口分级：compact / medium / expanded / wide。"""
    if width >= L.wide:
        return "wide"
    if width >= L.expanded:
        return "expanded"
    return "medium" if width >= L.medium else "compact"
