import math
from dataclasses import dataclass
from typing import Generic, TypeVar

T = TypeVar("T")


@dataclass(frozen=True)
class Themed(Generic[T]):
    """分亮暗的 token 值。"""

    light: T
    dark: T

    def of(self, dark: bool) -> T:
        return self.dark if dark else self.light


@dataclass(frozen=True)
class Spring:
    """COUI 弹簧：阻尼比 = 1 − bounce，刚度 = (2π / response)²，质量 1。"""

    bounce: float
    response: float

    @property
    def damping_ratio(self) -> float:
        return 1 - self.bounce

    @property
    def stiffness(self) -> float:
        return (2 * math.pi / (self.response or 1)) ** 2

    def at(self, t: float) -> float:
        """从 0 到 1、初速度为 0 的解析解，t 单位秒。"""
        w, z = 2 * math.pi / (self.response or 1), self.damping_ratio
        if abs(z - 1) < 1e-6:
            return 1 - math.exp(-w * t) * (1 + w * t)
        if z < 1:
            wd = w * math.sqrt(1 - z * z)
            return 1 - math.exp(-z * w * t) * (math.cos(wd * t) + z * w / wd * math.sin(wd * t))
        a, b = -w * (z - math.sqrt(z * z - 1)), -w * (z + math.sqrt(z * z - 1))
        return 1 + (b * math.exp(a * t) - a * math.exp(b * t)) / (a - b)

    def settle_ms(self) -> int:
        """最后一次偏离终点超过 0.2% 的时刻，按 10ms 取整，与网页烘焙曲线一致。"""
        last = 0.0
        for i in range(1, 4001):
            if abs(self.at(i / 1000) - 1) > 0.002:
                last = i / 1000
        return max(10, math.ceil(last * 100) * 10)


@dataclass(frozen=True)
class Curve:
    """三次贝塞尔缓动，同 CSS cubic-bezier。"""

    x1: float
    y1: float
    x2: float
    y2: float


@dataclass(frozen=True)
class TypeStyle:
    """字体档位：字号与行高为 Qt 逻辑像素。"""

    size: float
    line_height: float
    weight: int
