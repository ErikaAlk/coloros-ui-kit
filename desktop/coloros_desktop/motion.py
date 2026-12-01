import sys

from PySide6.QtCore import QEasingCurve, QObject, QPropertyAnimation, QVariantAnimation

from .runtime import Spring
from .tokens_g import CoTokens

# 各场景的进出场参数（spec 12 §1.4），名称与网页 coMotion、Compose CoMotionSpecs、Dart CoMotionSpecs 相同
SPECS = {
    "pressIn": CoTokens.touchMotion.candyPress,
    "pressOut": CoTokens.touchMotion.candyRelease,
    "state": CoTokens.motion.effects.medium,
    "menuIn": CoTokens.popupMenu.enterScale,
    "menuOut": CoTokens.popupMenu.exitScale,
    "tipIn": CoTokens.toolTip.enterScale,
    "panelSettle": CoTokens.panel.settle,
    "layout": CoTokens.motion.spatial.medium,
    "list": CoTokens.motion.effects.medium,
    "snackIn": CoTokens.snackBar.enter,
    "snackOut": CoTokens.snackBar.exit,
}


def reduced_motion() -> bool:
    """系统关闭了界面动画（Windows“显示 Windows 中的动画”）。其他系统 Qt 没有对应接口，按开启处理。"""
    if sys.platform != "win32":
        return False
    import ctypes

    enabled = ctypes.c_bool()
    # SPI_GETCLIENTAREAANIMATION = 0x1042
    ok = ctypes.windll.user32.SystemParametersInfoW(0x1042, 0, ctypes.byref(enabled), 0)
    if not ok:
        raise ctypes.WinError()
    return not enabled.value


SAMPLES = 32


def spring_keys(spring: Spring, start, end) -> list[tuple[float, object]]:
    """把弹簧按时间采样成关键帧，帧间线性插值，与网页烘焙的 linear() 曲线同一做法；可以略微越过终点。
    不用 QEasingCurve 自定义函数：PySide6 在 Windows 上调用 Python 缓动函数会访问越界崩溃。"""
    total = spring.settle_ms() / 1000
    return [(i / SAMPLES, start + (end - start) * spring.at(i / SAMPLES * total)) for i in range(SAMPLES)] + [(1.0, end)]


def animate(target: QObject, prop: bytes, end, spring: Spring, parent: QObject | None = None) -> QVariantAnimation:
    """从当前值走到 end（数值、QPoint、QPointF）。重复调用时从当前显示值继续；减少动态效果时直接到位。"""
    name = prop.decode()
    anim = target.findChild(QPropertyAnimation, f"co:{name}")
    if anim is None:
        anim = QPropertyAnimation(target, prop, parent or target)
        anim.setObjectName(f"co:{name}")
    anim.stop()
    if reduced_motion():
        target.setProperty(name, end)
        return anim
    anim.setDuration(spring.settle_ms())
    anim.setEasingCurve(QEasingCurve.Type.Linear)
    anim.setKeyValues(spring_keys(spring, target.property(name), end))
    anim.start()
    return anim
