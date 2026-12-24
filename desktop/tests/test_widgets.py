import os

os.environ.setdefault("QT_QPA_PLATFORM", "offscreen")

import pytest
from PySide6.QtCore import QPoint, Qt
from PySide6.QtTest import QTest
from PySide6.QtWidgets import QApplication, QLabel, QPushButton, QVBoxLayout, QWidget

from coloros_desktop.rules import Side
from coloros_desktop.theme import apply, stylesheet
from coloros_desktop.tokens_g import CoTokens
from coloros_desktop.widgets import SortableList, ToastHost, place_popup

F = CoTokens.floating


@pytest.fixture(scope="module")
def app():
    a = QApplication.instance() or QApplication([])
    apply(a)
    assert not a.isEffectEnabled(Qt.UIEffect.UI_AnimateMenu)
    a.setStyleSheet(stylesheet(dark=False))
    return a


def test_toast_times_out_and_pauses_on_hover(app):
    window = QWidget()
    window.resize(800, 600)
    host = ToastHost(window)
    window.show()
    toast = host.show_toast("已保存")
    QTest.qWait(CoTokens.snackBar.duration - 600)
    assert len(host.cards) == 1
    host.hovered = True
    QTest.qWait(1200)
    assert len(host.cards) == 1
    host.hovered = False
    QTest.qWait(1200)
    assert host.cards == []
    del toast


def test_toast_stack_and_update(app):
    window = QWidget()
    window.resize(800, 600)
    host = ToastHost(window)
    window.show()
    for n in "一二三四":
        host.show_toast(f"第{n}条通知", sticky=True)
    QTest.qWait(50)
    assert [c.isVisible() for c in host.cards] == [True, True, True, False]
    front = host.cards[0]
    assert front.y() + front.height() == window.height() - CoTokens.desktop.toastBottom
    loading = host.show_toast("正在同步…", kind="loading")
    host.update_toast(loading, "已同步", kind="success")
    assert host.cards[0].title.text() == "已同步"


def _bottom_button(window: QWidget) -> tuple[QPushButton, list]:
    clicks = []
    button = QPushButton("保存", window)
    button.setGeometry(16, window.height() - 56, 96, 32)
    button.clicked.connect(lambda: clicks.append(True))
    return button, clicks


@pytest.mark.parametrize("before_show", [True, False])
def test_toast_host_does_not_block_window(app, before_show):
    window = QWidget()
    window.resize(800, 600)
    button, clicks = _bottom_button(window)
    if before_show:
        host = ToastHost(window)
        window.show()
    else:
        window.show()
        host = ToastHost(window)
    QTest.qWait(50)
    QTest.mouseClick(button, Qt.MouseButton.LeftButton)
    assert clicks == [True]
    host.show_toast("已保存", sticky=True)
    QTest.qWait(50)
    card = host.cards[0]
    assert card.isVisible()
    # 有提示时，卡片以外的底部区域照常接收点击
    assert not card.geometry().intersects(button.geometry())
    QTest.mouseClick(button, Qt.MouseButton.LeftButton)
    assert clicks == [True, True]
    assert window.childAt(card.geometry().center()) in (card, *card.findChildren(QWidget))


def test_toast_queue_counts_only_while_visible(app):
    window = QWidget()
    window.resize(800, 600)
    host = ToastHost(window)
    window.show()
    undone = []
    host.show_toast("已归档 3 篇笔记", action=("撤销", lambda: undone.append(True)))
    for n in "一二三":
        host.show_toast(f"第{n}条通知")
    QTest.qWait(CoTokens.snackBar.duration + 600)
    # 前三条到时关闭，第四条刚补位，仍在
    assert [c.title.text() for c in host.cards] == ["已归档 3 篇笔记"]
    card = host.cards[0]
    QTest.qWait(200)
    assert card.isVisible()
    QTest.mouseClick(card.button, Qt.MouseButton.LeftButton)
    assert undone == [True]


def test_toast_swipe_dismisses(app):
    window = QWidget()
    window.resize(800, 600)
    host = ToastHost(window)
    window.show()
    host.show_toast("笔记已恢复至原笔记本", sticky=True)
    QTest.qWait(50)
    card = host.cards[0]
    QTest.mousePress(card, Qt.MouseButton.LeftButton, pos=QPoint(10, 10))
    QTest.mouseMove(card, QPoint(80, 10), 20)
    QTest.mouseRelease(card, Qt.MouseButton.LeftButton, pos=QPoint(80, 10), delay=20)
    assert host.cards == []


def test_sortable_keyboard_and_menu(app):
    seen = []
    view = SortableList(["甲", "乙", "丙"])
    view.reordered.connect(seen.append)
    view.show()
    view.setFocus()
    view.setCurrentRow(0)
    QTest.keyClick(view, Qt.Key.Key_Down, Qt.KeyboardModifier.AltModifier)
    assert view.items() == ["乙", "甲", "丙"]
    view.move_to(2, 0)
    assert view.items() == ["丙", "乙", "甲"]
    assert seen[-1] == ["丙", "乙", "甲"]
    assert "第 1 项，共 3 项" in view.accessibleDescription()


def test_popup_flips_near_bottom(app):
    window = QWidget()
    window.resize(400, 400)
    window.show()
    screen = window.screen().availableGeometry()
    window.move(screen.left(), screen.bottom() - 400)
    anchor = QPushButton("排序", window)
    anchor.setGeometry(10, 360, 80, 32)
    popup = QWidget(None, Qt.WindowType.Popup)
    popup.setFixedSize(200, 300)
    placement = place_popup(popup, anchor)
    assert placement.side.value == "top"
    assert popup.y() + 300 <= anchor.mapToGlobal(QPoint(0, 0)).y()


def _anchor_in_middle(width: int, top: int = 100):
    window = QWidget()
    window.resize(width, 400)
    window.show()
    screen = window.screen().availableGeometry()
    window.move(screen.left(), screen.top())
    anchor = QPushButton("详情", window)
    anchor.setGeometry(width // 2 - 40, top, 80, 32)
    return window, anchor, screen


def test_popup_that_fits_no_side_stays_inside_screen(app):
    # 离屏屏幕 800×800：锚点在 y=250，固定 520×600 的浮层右侧、下方、上方都放不下，
    # 收进整个可用区（784×784 放得下），实际尺寸不变，四边都在可用区里
    window, anchor, screen = _anchor_in_middle(800, 250)
    assert (screen.width(), screen.height()) == (800, 800)
    popup = QWidget(None, Qt.WindowType.Popup)
    popup.setFixedSize(520, 600)
    place_popup(popup, anchor, Side.RIGHT)
    m = F.marginDesktop
    assert (popup.width(), popup.height()) == (520, 600)
    assert screen.left() + m <= popup.x() and popup.x() + popup.width() <= screen.right() + 1 - m
    assert screen.top() + m <= popup.y() and popup.y() + popup.height() <= screen.bottom() + 1 - m


def test_popup_larger_than_screen_sticks_to_top_left(app):
    # 比整个可用区还大的浮层贴可用区左上角，超出部分落在右侧和下方
    window, anchor, screen = _anchor_in_middle(800, 250)
    popup = QWidget(None, Qt.WindowType.Popup)
    popup.setFixedSize(900, 900)
    place_popup(popup, anchor, Side.RIGHT)
    m = F.marginDesktop
    assert (popup.x(), popup.y()) == (screen.left() + m, screen.top() + m)


def test_popup_that_cannot_shrink_moves_below(app):
    # 离屏屏幕 800 宽，左右各只剩约 340：固定 520 宽的浮层缩不下，换到锚点下方，整块留在屏幕可用区里
    window, anchor, screen = _anchor_in_middle(800)
    assert screen.width() == 800
    popup = QWidget(None, Qt.WindowType.Popup)
    popup.setFixedSize(520, 200)
    placement = place_popup(popup, anchor, Side.RIGHT)
    margin = F.marginDesktop
    assert placement.side == Side.BOTTOM
    assert (popup.width(), popup.height()) == (520, 200)
    assert screen.left() + margin <= popup.x() and popup.x() + popup.width() <= screen.right() + 1 - margin
    assert popup.y() >= anchor.mapToGlobal(QPoint(0, anchor.height())).y()


def test_popup_that_can_shrink_fits_beside_anchor(app):
    # 有布局的浮层按可用宽度重新排版，实际大小不超过定位器给的上限
    window, anchor, screen = _anchor_in_middle(800)
    popup = QWidget(None, Qt.WindowType.Popup)
    layout = QVBoxLayout(popup)
    label = QLabel("仅在连接 Wi-Fi 时同步附件，移动网络下暂停同步，" * 6)
    label.setWordWrap(True)
    layout.addWidget(label)
    placement = place_popup(popup, anchor, Side.RIGHT)
    # 两侧都放不下原始宽度时取空间大的一侧，按那一侧的宽度换行
    assert placement.side in (Side.LEFT, Side.RIGHT)
    assert popup.width() <= placement.max_width
    assert screen.left() + F.marginDesktop <= popup.x() and popup.x() + popup.width() <= screen.right() + 1 - F.marginDesktop
    left = anchor.mapToGlobal(QPoint(0, 0)).x()
    assert popup.x() + popup.width() <= left or popup.x() >= left + anchor.width()
