import xml.etree.ElementTree as ET
from pathlib import Path

from PySide6.QtCore import QByteArray, QRectF, Qt
from PySide6.QtGui import QColor, QIcon, QPainter, QPixmap
from PySide6.QtSvg import QSvgRenderer

from .tokens_g import CoTokens

# 功能图标来自 Lucide 1.85（ISC，许可证在 icons/LICENSE），24 画布；按 token 线宽 1.4 画，颜色随调用方
DIR = Path(__file__).parent / "icons"
ET.register_namespace("", "http://www.w3.org/2000/svg")


def pixmap(name: str, size: int = CoTokens.icon.desktop, color: QColor | None = None, ratio: float = 2.0) -> QPixmap:
    """画一个 Lucide 图标。线宽换算到 24 画布，任何尺寸看上去都是 1.4。"""
    root = ET.parse(DIR / f"{name}.svg").getroot()
    root.set("stroke-width", f"{CoTokens.icon.stroke * 24 / size:.3f}")
    root.set("stroke", (color or QColor("#000000")).name(QColor.NameFormat.HexRgb))
    renderer = QSvgRenderer(QByteArray(ET.tostring(root)))
    out = QPixmap(round(size * ratio), round(size * ratio))
    out.setDevicePixelRatio(ratio)
    out.fill(Qt.GlobalColor.transparent)
    painter = QPainter(out)
    renderer.render(painter, QRectF(0, 0, size, size))
    painter.end()
    return out


def icon(name: str, size: int = CoTokens.icon.desktop, color: QColor | None = None) -> QIcon:
    return QIcon(pixmap(name, size, color))
