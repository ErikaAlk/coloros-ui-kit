from dataclasses import dataclass, field
from itertools import count

from PySide6.QtCore import QElapsedTimer, QEvent, QObject, QPoint, QPointF, Qt, QTimer, Signal
from PySide6.QtGui import QAccessible, QAccessibleEvent, QGuiApplication
from PySide6.QtWidgets import (
    QAbstractItemView, QGraphicsDropShadowEffect, QHBoxLayout, QLabel, QListWidget, QListWidgetItem, QMenu, QPushButton, QVBoxLayout,
    QWidget,
)

from . import icons, rules
from .motion import SPECS, animate
from .theme import color, is_dark
from .tokens_g import CoTokens

T = CoTokens.toast
N = CoTokens.snackBar
F = CoTokens.floating
D = CoTokens.drag
K = CoTokens.desktop


def place_popup(popup: QWidget, anchor: QWidget, side: rules.Side = rules.Side.BOTTOM, align: rules.Align = rules.Align.CENTER) -> rules.Placement:
    """把浮层放到锚点旁边：屏幕可用区扣掉键鼠边缘留白，按统一规则翻转、平移、限高（spec 12 §2）。

    浮层先按可用宽高重新布局，再按排好的实际尺寸摆放。控件缩不到这一侧的可用尺寸（固定尺寸或最小尺寸太大）时，
    换到另一条轴（左右换成下方，上下换成右侧），那里交叉方向可用整个可用区；比整个可用区还大时左上角贴可用区，
    超出部分落在右侧和下方。没有可用空间时隐藏浮层，调用方不要再 show。"""
    top_left = anchor.mapToGlobal(QPoint(0, 0))
    a = rules.Rect(top_left.x(), top_left.y(), top_left.x() + anchor.width(), top_left.y() + anchor.height())
    screen = (anchor.screen() or QGuiApplication.primaryScreen()).availableGeometry()
    m = F.marginDesktop
    area = rules.bounds(rules.Rect(screen.left(), screen.top(), screen.right() + 1, screen.bottom() + 1), a, (m, m, m, m))
    # 没有布局的控件 sizeHint 无效，取最小尺寸
    hint = popup.sizeHint().expandedTo(popup.minimumSize())
    least = popup.minimumSizeHint().expandedTo(popup.minimumSize())
    p = rules.place(a, hint.width(), hint.height(), area, side, align)
    if least.width() > p.max_width or least.height() > p.max_height:
        other = rules.Side.BOTTOM if side in (rules.Side.LEFT, rules.Side.RIGHT) else rules.Side.RIGHT
        p = rules.place(a, hint.width(), hint.height(), area, other, align)
    if p.hidden:
        popup.hide()
        return p
    # 上限不低于控件的最小尺寸：Qt 会把最小尺寸压到上限，固定尺寸的控件因此被挤坏
    popup.setMaximumSize(max(int(p.max_width), least.width()), max(int(p.max_height), least.height()))
    popup.adjustSize()
    p = rules.place(a, popup.width(), popup.height(), area, p.side, align)
    popup.move(round(p.x), round(p.y))
    return p


@dataclass
class Toast:
    text: str
    description: str | None = None
    kind: str = "message"  # message / success / error / loading
    action: tuple[str, object] | None = None
    duration: int | None = None
    id: int = field(default_factory=count().__next__)
    left: int = 0


class _ToastCard(QWidget):
    closed = Signal()

    def __init__(self, toast: Toast, host: "ToastHost"):
        super().__init__(host.window)
        self.host = host
        self.toast = toast
        self.setObjectName("coToast")
        self.setAttribute(Qt.WidgetAttribute.WA_StyledBackground)
        self.setAccessibleName(toast.text)
        row = QHBoxLayout(self)
        row.setContentsMargins(N.paddingH, N.paddingV, N.paddingH, N.paddingV)
        row.setSpacing(T.iconGap)
        self.glyph = QLabel()
        self.glyph.setFixedSize(T.icon, T.icon)
        row.addWidget(self.glyph, 0, Qt.AlignmentFlag.AlignTop)
        texts = QVBoxLayout()
        texts.setSpacing(T.descriptionGap)
        self.title = QLabel(toast.text)
        self.title.setWordWrap(True)
        texts.addWidget(self.title)
        self.desc = QLabel(toast.description or "")
        self.desc.setObjectName("coToastDescription")
        self.desc.setVisible(bool(toast.description))
        texts.addWidget(self.desc)
        row.addLayout(texts, 1)
        self.button = QPushButton()
        self.button.setVisible(False)
        row.addWidget(self.button)
        self.refresh()
        shadow = QGraphicsDropShadowEffect(self)
        shadow.setBlurRadius(F.shadowBlur)
        shadow.setOffset(0, F.shadowY)
        c = color("label1")
        c.setAlphaF(F.shadowAlpha.of(is_dark()))
        shadow.setColor(c)
        self.setGraphicsEffect(shadow)
        self._press: QPointF | None = None
        self._dx = 0.0
        self._time = 0

    def refresh(self) -> None:
        t = self.toast
        glyph = {"loading": ("loader-circle", "label2"), "success": ("check", "success"), "error": ("circle-alert", "error")}.get(t.kind)
        self.glyph.setVisible(glyph is not None)
        if glyph:
            self.glyph.setPixmap(icons.pixmap(glyph[0], T.icon, color(glyph[1])))
        self.title.setText(t.text)
        self.desc.setText(t.description or "")
        self.desc.setVisible(bool(t.description))
        self.button.setVisible(bool(t.action))
        if t.action:
            self.button.setText(t.action[0])
            self.button.clicked.connect(self._act)
        self.setAccessibleName(t.text)
        self.setMaximumWidth(T.maxWidth)
        self.adjustSize()

    def _act(self) -> None:
        self.button.clicked.disconnect(self._act)
        self.closed.emit()
        self.toast.action[1]()

    # 左右拖动关闭：松手时滑过距离或速度达到阈值
    def mousePressEvent(self, e):
        self._press, self._time, self._dx = e.position(), e.timestamp(), 0.0

    def mouseMoveEvent(self, e):
        if self._press is not None:
            self._dx = e.position().x() - self._press.x()
            self.move(self.property("restX") + round(self._dx), self.y())

    def mouseReleaseEvent(self, e):
        if self._press is None:
            return
        dt = max(1, e.timestamp() - self._time) / 1000
        self._press = None
        if self.toast.kind != "loading" and rules.toast_dismisses(self._dx, self._dx / dt):
            self.closed.emit()
        else:
            self.host.layout_cards()


class ToastHost(QObject):
    """轻提示容器（spec 12 §3）：卡片直接放在窗口上、底部居中，距底 24，窗口其余区域照常接收点击；
    悬停在卡片上时暂停计时并展开堆叠；停留时间只在可见时计算。Esc 不关闭，Tab 可以进入。窗口显示前后创建都可以。"""

    def __init__(self, window: QWidget):
        super().__init__(window)
        self.cards: list[_ToastCard] = []
        self.hovered = False
        self.timer = QTimer(self)
        self.timer.setInterval(50)
        self.timer.timeout.connect(self._tick)
        self.clock = QElapsedTimer()
        # 指针从一张卡移到相邻一张时会先离开，稍后再确认是否真的离开了堆叠
        self.leave = QTimer(self)
        self.leave.setSingleShot(True)
        self.leave.setInterval(CoTokens.motion.duration.moment)
        self.leave.timeout.connect(self._check_hover)
        window.installEventFilter(self)

    @property
    def window(self) -> QWidget:
        # 窗口经 Qt 的父子关系取，不在 Python 里另存引用：窗口拥有本对象，再反过来引用窗口会成环，窗口关掉后也释放不了
        return self.parent()

    def eventFilter(self, obj: QObject, e: QEvent) -> bool:
        if obj is self.window:
            if e.type() == QEvent.Type.Resize:
                self.layout_cards()
        elif e.type() == QEvent.Type.Enter:
            self.leave.stop()
            self._set_hovered(True)
        elif e.type() == QEvent.Type.Leave:
            self.leave.start()
        return False

    def _check_hover(self) -> None:
        self._set_hovered(any(c.isVisible() and c.underMouse() for c in self.cards))

    def _set_hovered(self, hovered: bool) -> None:
        if hovered != self.hovered:
            self.hovered = hovered
            self.layout_cards()

    def show_toast(self, text: str, description: str | None = None, kind: str = "message", action=None, sticky: bool = False) -> Toast:
        default = None if kind == "loading" else T.durationAction if action else T.durationError if kind == "error" else N.duration
        toast = Toast(text, description, kind, action, None if sticky else default)
        toast.left = toast.duration or 0
        card = _ToastCard(toast, self)
        card.closed.connect(lambda: self.dismiss(toast))
        card.installEventFilter(self)
        card.show()
        self.cards.insert(0, card)
        if not self.timer.isActive():
            self.clock.start()
            self.timer.start()
        self.layout_cards()
        QAccessible.updateAccessibility(QAccessibleEvent(card, QAccessible.Event.Alert))
        return toast

    def update_toast(self, toast: Toast, text: str, kind: str = "message", description: str | None = None) -> None:
        """原位换内容：进行中到成功或失败。"""
        card = next(c for c in self.cards if c.toast is toast)
        toast.text, toast.kind, toast.description = text, kind, description
        toast.duration = T.durationError if kind == "error" else N.duration
        toast.left = toast.duration
        card.refresh()
        self.layout_cards()

    def dismiss(self, toast: Toast) -> None:
        card = next((c for c in self.cards if c.toast is toast), None)
        if card is None:
            return
        self.cards.remove(card)
        card.deleteLater()
        if not self.cards:
            self.timer.stop()
            self.hovered = False
        self._check_hover()
        self.layout_cards()

    def _tick(self) -> None:
        # 按实际流逝时间扣减，Windows 计时器粒度约 15.6ms，不能假定每次正好 50ms
        elapsed = self.clock.restart()
        if self.hovered:
            return
        # 停留时间只在可见时计算：排在第 visible 条之后的，等前面的关闭补位后才开始走
        for card in self.cards[: T.visible]:
            t = card.toast
            if t.duration is None:
                continue
            t.left -= elapsed
            if t.left <= 0:
                self.dismiss(t)

    def layout_cards(self) -> None:
        heights = [c.sizeHint().height() for c in self.cards]
        slots = rules.toast_slots(heights, expanded=self.hovered and len(self.cards) > 1)
        base = self.window.height() - K.toastBottom
        # 后面的先排，最前一条最后 raise，压在上面
        for card, slot, h in zip(reversed(self.cards), reversed(slots), reversed(heights)):
            card.adjustSize()
            x = (self.window.width() - card.width()) // 2
            card.setProperty("restX", x)
            card.setVisible(slot.alpha > 0)
            target = QPoint(x, round(base - h + slot.offset))
            if card.property("placed") is None:
                card.setProperty("placed", True)
                card.move(target)
            else:
                animate(card, b"pos", target, SPECS["layout"])
            card.raise_()


class SortableList(QListWidget):
    """拖拽排序列表（spec 12 §4）：鼠标移动 5 起拖，靠近上下边缘 56 以内自动滚动；
    Alt+↑ / Alt+↓ 用键盘移动当前项；右键菜单有上移、下移、移到最前、移到最后。顺序变化时发出 reordered。"""

    reordered = Signal(list)

    def __init__(self, items: list[str], parent: QWidget | None = None):
        super().__init__(parent)
        self.setObjectName("coSortable")
        self.setDragDropMode(QAbstractItemView.DragDropMode.InternalMove)
        self.setDefaultDropAction(Qt.DropAction.MoveAction)
        self.setAutoScroll(True)
        self.setAutoScrollMargin(D.edge)
        self.setDropIndicatorShown(True)
        self.setAccessibleName("可排序列表")
        QGuiApplication.styleHints().setStartDragDistance(D.startDistance)
        for text in items:
            QListWidgetItem(text, self)
        self.model().rowsMoved.connect(self._emit)

    def keyPressEvent(self, e):
        if e.modifiers() == Qt.KeyboardModifier.AltModifier and e.key() in (Qt.Key.Key_Up, Qt.Key.Key_Down):
            self.move_current(-1 if e.key() == Qt.Key.Key_Up else 1)
            return
        super().keyPressEvent(e)

    def items(self) -> list[str]:
        return [self.item(i).text() for i in range(self.count())]

    def _emit(self, *_):
        self.reordered.emit(self.items())

    def move_to(self, row: int, target: int) -> None:
        target = max(0, min(self.count() - 1, target))
        if row == target:
            return
        item = self.takeItem(row)
        self.insertItem(target, item)
        self.setCurrentRow(target)
        self.setAccessibleDescription(f"{item.text()}已移到第 {target + 1} 项，共 {self.count()} 项")
        QAccessible.updateAccessibility(QAccessibleEvent(self, QAccessible.Event.DescriptionChanged))
        self._emit()

    def move_current(self, by: int) -> None:
        if self.currentRow() >= 0:
            self.move_to(self.currentRow(), self.currentRow() + by)

    def contextMenuEvent(self, e):
        row = self.indexAt(e.pos()).row()
        if row < 0:
            return
        menu = QMenu(self)
        last = self.count() - 1
        for text, target in (("上移", row - 1), ("下移", row + 1), ("移到最前", 0), ("移到最后", last)):
            action = menu.addAction(text)
            action.setEnabled(0 <= target <= last and target != row)
            action.triggered.connect(lambda _=False, t=target: self.move_to(row, t))
        menu.exec(e.globalPos())
