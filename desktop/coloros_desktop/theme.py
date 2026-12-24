from PySide6.QtGui import QColor, QFont, QGuiApplication
from PySide6.QtCore import Qt

from .tokens_g import CoTokens

C = CoTokens.color
K = CoTokens.desktop


def is_dark() -> bool:
    return QGuiApplication.styleHints().colorScheme() == Qt.ColorScheme.Dark


def color(name: str, dark: bool | None = None) -> QColor:
    """取颜色 token；值为 #AARRGGBB。"""
    themed = getattr(C, name)
    return QColor(themed.of(is_dark() if dark is None else dark))


def rgba(c: QColor) -> str:
    return f"rgba({c.red()}, {c.green()}, {c.blue()}, {c.alphaF():.3f})"


def font(style, scale: float = 1.0) -> QFont:
    """按字体档位建 QFont；scale 为 Windows“文本大小”倍数（DESIGN 第 16.1 节）。"""
    f = QFont()
    f.setPixelSize(round(style.size * scale))
    f.setWeight(QFont.Weight(style.weight))
    return f


def apply(app) -> None:
    """装上本库样式，并关掉 Qt 自带的菜单、下拉与提示动画，免得和本库动效叠在一起（DESIGN 第 16.4 节）。"""
    for effect in (Qt.UIEffect.UI_AnimateMenu, Qt.UIEffect.UI_FadeMenu, Qt.UIEffect.UI_AnimateCombo, Qt.UIEffect.UI_AnimateTooltip, Qt.UIEffect.UI_FadeTooltip):
        app.setEffectEnabled(effect, False)
    app.setStyleSheet(stylesheet())
    app.styleHints().colorSchemeChanged.connect(lambda _: app.setStyleSheet(stylesheet()))


def stylesheet(dark: bool | None = None) -> str:
    """只给本库命名的容器上样式，不写会命中所有子类的全局 QSS（DESIGN 第 16.8 节）。"""
    d = is_dark() if dark is None else dark

    def c(n: str) -> str:
        return rgba(color(n, d))

    return f"""
#coPage {{ background: {c('bgGrouped')}; }}
#coCard {{ background: {c('card')}; border-radius: {K.cardRadius}px; }}
#coToast {{ background: {rgba(QColor(CoTokens.snackBar.bg.of(d)))}; border-radius: {CoTokens.snackBar.multiLineRadius}px; }}
#coToast QLabel {{ color: {c('label1')}; }}
#coToast QLabel#coToastDescription {{ color: {c('label2')}; }}
#coToast QPushButton {{ color: {c('primaryText')}; background: transparent; border: none; font-weight: 500; }}
#coSortable {{ background: {c('card')}; border: none; border-radius: {K.cardRadius}px; outline: none; }}
#coSortable::item {{ min-height: {K.row}px; padding: 0 16px; color: {c('label1')}; border: none; }}
#coSortable::item:hover {{ background: {c('hover')}; }}
#coSortable::item:selected {{ background: {c('press')}; color: {c('label1')}; }}
"""
