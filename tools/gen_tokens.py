"""由 tokens/coloros17.json 生成各端 token：Kotlin（Compose / 材质桥）、Dart、TypeScript、CSS 与 Tailwind 主题、Python（桌面）、DTCG 与 Penpot。

用法：python tools/gen_tokens.py          生成
      python tools/gen_tokens.py --check  只校验生成物与 JSON 一致（不一致退出码 1）

值的写法见 JSON 顶部 $comment。叶子值可以是 {light, dark}；{bounce, response} 是弹簧；
{size, lineHeight, weight} 是字体档位；{x1, y1, x2, y2} 是三次贝塞尔缓动（同 DTCG cubicBezier）；
数字列表是浮点数组。以 $ 开头的键是注释，跳过。
"""
import json
import keyword
import math
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "tokens" / "coloros17.json"
OUT_KIT = ROOT / "android/kit/src/main/kotlin/click/erikaalk/coloroskit/tokens/CoTokens.kt"
OUT_BRIDGE = ROOT / "android/bridge/src/main/kotlin/click/erikaalk/coloroskit/bridge/BridgeTokens.kt"
OUT_DART = ROOT / "flutter/lib/src/tokens.g.dart"
OUT_TS = ROOT / "web/tokens.g.ts"
OUT_DTCG = ROOT / "tokens/coloros17.tokens.json"
OUT_CSS = ROOT / "web/src/styles/tokens.g.css"
OUT_PY = ROOT / "desktop/coloros_desktop/tokens_g.py"
OUT_PENPOT = ROOT / "tokens/coloros17.penpot.json"
BRIDGE_KEYS = ("radius", "shadow", "caustic", "material")  # 材质桥只需要这几棵子树
HEADER = "由 tools/gen_tokens.py 从 tokens/coloros17.json 生成，不要手改。"
DART_RESERVED = {"switch", "default", "class", "new", "is", "in", "do", "if", "else", "enum", "var", "void", "with", "case", "const", "final"}

UNIT = re.compile(r"^(-?\d+(?:\.\d+)?)(dp|sp|px|ms)$")
COMPOSE_BLEND = {"COLOR_DODGE": "ColorDodge", "LUMINOSITY": "Luminosity", "OVERLAY": "Overlay",
                 "SRC_OVER": "SrcOver", "PLUS": "Plus", "SOFT_LIGHT": "Softlight", "LIGHTEN": "Lighten"}
DART_BLEND = {"COLOR_DODGE": "colorDodge", "LUMINOSITY": "luminosity", "OVERLAY": "overlay",
              "SRC_OVER": "srcOver", "PLUS": "plus", "SOFT_LIGHT": "softLight", "LIGHTEN": "lighten"}
# CSS mix-blend-mode 名称，React Native 的 mixBlendMode 与网页通用
CSS_BLEND = {"COLOR_DODGE": "color-dodge", "LUMINOSITY": "luminosity", "OVERLAY": "overlay",
             "SRC_OVER": "normal", "PLUS": "plus-lighter", "SOFT_LIGHT": "soft-light", "LIGHTEN": "lighten"}
TS_IDENT = re.compile(r"^[A-Za-z_$][A-Za-z0-9_$]*$")


def dart_id(k):
    """Dart 保留字加下划线后缀，例如 switch -> switch_。"""
    return k + "_" if k in DART_RESERVED else k


def pascal(k):
    return k[0].upper() + k[1:]


def is_themed(v):
    return isinstance(v, dict) and set(v) == {"light", "dark"}


def is_spring(v):
    return isinstance(v, dict) and set(v) == {"bounce", "response"}


def is_type(v):
    return isinstance(v, dict) and set(v) == {"size", "lineHeight", "weight"}


def is_curve(v):
    return isinstance(v, dict) and set(v) == {"x1", "y1", "x2", "y2"}


def is_polynomial(v):
    return isinstance(v, dict) and set(v) == {"polynomial"} and isinstance(v["polynomial"], list) and len(v["polynomial"]) == 10


def is_leaf_dict(v):
    return is_themed(v) or is_spring(v) or is_type(v) or is_curve(v) or is_polynomial(v)


def num(s):
    f = float(s)
    return str(int(f)) if f.is_integer() else repr(f)


def fnum(x):  # Kotlin Float 字面量
    s = repr(float(x))
    return s + "f"


def color_hex(s):
    h = s[1:].upper()
    if len(h) == 6:
        h = "FF" + h
    assert len(h) == 8, s
    return "0x" + h


class Lang:
    def leaf(self, v):
        if isinstance(v, bool):
            return "true" if v else "false"
        if isinstance(v, int):
            return self.int_(v)
        if isinstance(v, float):
            return self.float_(v)
        if isinstance(v, str):
            if v.startswith("#"):
                return self.color(color_hex(v))
            if v.startswith("blend:"):
                return self.blend(v[6:])
            m = UNIT.match(v)
            if m:
                return getattr(self, m.group(2))(m.group(1))
            return self.string(v)
        if is_themed(v):
            return self.themed(self.leaf(v["light"]), self.leaf(v["dark"]))
        if is_spring(v):
            return self.spring(v["bounce"], v["response"])
        if is_type(v):
            return self.type_(v)
        if is_curve(v):
            return self.curve(v["x1"], v["y1"], v["x2"], v["y2"])
        if is_polynomial(v):
            return self.polynomial(v["polynomial"])
        if isinstance(v, list):
            return self.floats(v)
        raise ValueError(f"无法识别的值：{v!r}")


class KitKotlin(Lang):
    def int_(self, v): return str(v)
    def float_(self, v): return fnum(v)
    def string(self, v): return json.dumps(v, ensure_ascii=False)
    def color(self, h): return f"androidx.compose.ui.graphics.Color({h})"
    def blend(self, n): return f"androidx.compose.ui.graphics.BlendMode.{COMPOSE_BLEND[n]}"
    def dp(self, n): return f"({num(n)}).dp"
    def sp(self, n): return f"({num(n)}).sp"
    def px(self, n): return fnum(n)
    def ms(self, n): return str(int(float(n)))
    def themed(self, a, b): return f"Themed({a}, {b})"
    def spring(self, b, r): return f"CoSpring({fnum(b)}, {fnum(r)})"
    def type_(self, v): return f"CoTypeStyle({self.leaf(v['size'])}, {self.leaf(v['lineHeight'])}, {v['weight']})"
    def curve(self, a, b, c, d): return f"CoCurve({fnum(a)}, {fnum(b)}, {fnum(c)}, {fnum(d)})"
    def polynomial(self, a): return "CoPolynomialCurve(floatArrayOf(" + ", ".join(fnum(x) for x in a) + "))"
    def floats(self, a): return "floatArrayOf(" + ", ".join(fnum(x) for x in a) + ")"

    def emit(self, tree):
        out = [f"// {HEADER}", "package click.erikaalk.coloroskit.tokens", "",
               "import androidx.compose.ui.unit.dp", "import androidx.compose.ui.unit.sp", "",
               "@Suppress(\"unused\", \"ClassName\")", "object CoTokens {"]
        self._obj(tree, out, 1)
        out.append("}")
        return "\n".join(out) + "\n"

    def _obj(self, node, out, depth):
        pad = "    " * depth
        for k, v in node.items():
            if k.startswith("$"):
                continue
            if isinstance(v, dict) and not is_leaf_dict(v):
                out.append(f"{pad}object {pascal(k)} {{")
                self._obj(v, out, depth + 1)
                out.append(f"{pad}}}")
            else:
                out.append(f"{pad}val {k} = {self.leaf(v)}")


class BridgeKotlin(KitKotlin):
    def color(self, h): return f"{h}.toInt()"
    def blend(self, n): return f"android.graphics.BlendMode.{n}"
    def dp(self, n): return fnum(n)
    def sp(self, n): return fnum(n)
    def themed(self, a, b): return f"BThemed({a}, {b})"

    def emit(self, tree):
        out = [f"// {HEADER}", "// 只含材质相关子树；dp 值未换算，调用处乘 density。",
               "package click.erikaalk.coloroskit.bridge", "",
               "@Suppress(\"unused\", \"ClassName\")", "object BridgeTokens {"]
        self._obj({k: tree[k] for k in BRIDGE_KEYS}, out, 1)
        out.append("}")
        return "\n".join(out) + "\n"


class Dart(Lang):
    def int_(self, v): return str(v)
    def float_(self, v): return repr(float(v))
    def string(self, v): return "'" + v.replace("\\", "\\\\").replace("'", "\\'") + "'"
    def color(self, h): return f"Color({h})"
    def blend(self, n): return f"BlendMode.{DART_BLEND[n]}"
    def dp(self, n): return repr(float(n))
    def sp(self, n): return repr(float(n))
    def px(self, n): return repr(float(n))
    def ms(self, n): return f"Duration(milliseconds: {int(float(n))})"
    def themed(self, a, b): return f"Themed({a}, {b})"
    def spring(self, b, r): return f"CoSpring({float(b)!r}, {float(r)!r})"
    def type_(self, v): return f"CoTypeStyle({self.leaf(v['size'])}, {self.leaf(v['lineHeight'])}, {v['weight']})"
    def curve(self, a, b, c, d): return f"CoCurve({float(a)!r}, {float(b)!r}, {float(c)!r}, {float(d)!r})"
    def polynomial(self, a): return "CoPolynomialCurve([" + ", ".join(repr(float(x)) for x in a) + "])"
    def floats(self, a): return "[" + ", ".join(repr(float(x)) for x in a) + "]"

    def emit(self, tree):
        self.classes = []
        top = self._cls("CoTokens", tree)
        out = [f"// {HEADER}", "// dp/sp 为逻辑像素；px 为物理像素，使用时除以 devicePixelRatio。",
               "// ignore_for_file: prefer_const_declarations", "",
               "import 'dart:ui';", "", "import 'runtime.dart';", ""]
        out.append("abstract final class CoTokens {")
        for line in top:
            out.append("  static " + line)
        out.append("}")
        for name, lines in self.classes:
            out += ["", f"final class {name} {{", f"  const {name}._();"]
            out += ["  " + ln for ln in lines]
            out.append("}")
        return "\n".join(out) + "\n"

    def _cls(self, prefix, node):
        lines = []
        for k, v in node.items():
            if k.startswith("$"):
                continue
            if isinstance(v, dict) and not is_leaf_dict(v):
                name = prefix + pascal(k)
                self.classes.append((name, self._cls(name, v)))
                lines.append(f"final {name} {dart_id(k)} = const {name}._();")
            else:
                val = self.leaf(v)
                # const 构造的类里，字段初始化必须是常量表达式：构造调用要显式 const，字面量不能加
                if re.match(r"^([A-Z]\w*\(|\[)", val):
                    val = "const " + val
                lines.append(f"final {dart_id(k)} = {val};")
        return lines


class TypeScript(Lang):
    def int_(self, v): return str(v)
    def float_(self, v): return num(v)
    def string(self, v): return json.dumps(v, ensure_ascii=False)
    def color(self, h): return f"'#{h[4:]}{h[2:4]}'"  # 0xAARRGGBB -> #RRGGBBAA
    def blend(self, n): return f"'{CSS_BLEND[n]}'"
    def dp(self, n): return num(n)
    def sp(self, n): return num(n)
    def px(self, n): return num(n)
    def ms(self, n): return str(int(float(n)))
    def themed(self, a, b): return f"{{ light: {a}, dark: {b} }}"
    def spring(self, b, r): return f"{{ bounce: {num(b)}, response: {num(r)} }}"
    def type_(self, v): return f"{{ size: {self.leaf(v['size'])}, lineHeight: {self.leaf(v['lineHeight'])}, weight: {v['weight']} }}"
    def curve(self, a, b, c, d): return f"[{num(a)}, {num(b)}, {num(c)}, {num(d)}]"
    def polynomial(self, a): return "{ polynomial: [" + ", ".join(num(x) for x in a) + "] }"
    def floats(self, a): return "[" + ", ".join(num(x) for x in a) + "]"

    def emit(self, tree):
        out = [f"// {HEADER}",
               "// dp/sp 为逻辑像素；px 为物理像素，使用时除以设备像素比；颜色为 #RRGGBBAA；混合模式为 CSS mix-blend-mode 名称。",
               "", "export const CoTokens = {"]
        self._obj(tree, out, 1)
        out += ["} as const;", "", "export type CoTokensTree = typeof CoTokens;"]
        return "\n".join(out) + "\n"

    def _obj(self, node, out, depth):
        pad = "  " * depth
        for k, v in node.items():
            if k.startswith("$"):
                continue
            key = k if TS_IDENT.match(k) else json.dumps(k)
            if isinstance(v, dict) and not is_leaf_dict(v):
                out.append(f"{pad}{key}: {{")
                self._obj(v, out, depth + 1)
                out.append(f"{pad}}},")
            else:
                out.append(f"{pad}{key}: {self.leaf(v)},")


def dtcg_node(value):
    if is_curve(value):
        return {"$type": "cubicBezier", "$value": [value[key] for key in ("x1", "y1", "x2", "y2")]}
    if is_polynomial(value):
        # DTCG 没有多项式缓动；系数按 y = Σ aᵢ·t^(i+1) / Σaᵢ（截到 0–1）保存为扩展。
        return {"$extensions": {"click.erikaalk.polynomial10": value["polynomial"]}}
    if isinstance(value, dict):
        group = {key: dtcg_node(child) for key, child in value.items() if not key.startswith("$")}
        if "$comment" in value:
            group["$description"] = value["$comment"]
        if is_spring(value):
            group["$extensions"] = {"click.erikaalk.spring": {"parameters": ["bounce", "response"]}}
        if is_type(value):
            group["weight"]["$type"] = "fontWeight"
        return group
    if isinstance(value, (float, int)) and not isinstance(value, bool):
        return {"$type": "number", "$value": value}
    if isinstance(value, str):
        if value.startswith("#"):
            argb = bytes.fromhex(color_hex(value)[2:])
            return {"$type": "color", "$value": {"colorSpace": "srgb", "components": [x / 255 for x in argb[1:]], "alpha": argb[0] / 255}}
        match = UNIT.fullmatch(value)
        if match:
            magnitude, unit = match.groups()
            amount = float(magnitude)
            if unit == "ms":
                return {"$type": "duration", "$value": {"value": amount, "unit": unit}}
            return {"$type": "dimension", "$value": {"value": amount, "unit": "px"}, "$extensions": {"click.erikaalk.sourceUnit": unit}}
    # DTCG 没有混合模式或布尔类型；作为扩展元数据保留原值。
    return {"$extensions": {"click.erikaalk.sourceValue": value}}


def kebab(k):
    return re.sub(r"(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])", "-", k).lower()


def css_color(s):
    h = color_hex(s)
    return f"#{h[4:]}{h[2:4]}".lower()


def spring_step(bounce, response, t):
    """弹簧从 0 到 1、初速度为 0 的解析解。"""
    w, z = 2 * math.pi / (response or 1), 1 - bounce
    if abs(z - 1) < 1e-6:
        return 1 - math.exp(-w * t) * (1 + w * t)
    if z < 1:
        wd = w * math.sqrt(1 - z * z)
        return 1 - math.exp(-z * w * t) * (math.cos(wd * t) + z * w / wd * math.sin(wd * t))
    a, b = -w * (z - math.sqrt(z * z - 1)), -w * (z + math.sqrt(z * z - 1))
    return 1 + (b * math.exp(a * t) - a * math.exp(b * t)) / (a - b)


def spring_css(v):
    """把弹簧烘成 CSS linear() 曲线；时长取最后一次偏离终点 0.2% 的时刻，按 10ms 取整。"""
    step, last = 0.001, 0.0
    for i in range(1, 4001):
        if abs(spring_step(v["bounce"], v["response"], i * step) - 1) > 0.002:
            last = i * step
    ms = max(10, math.ceil(last * 100) * 10)
    points = [round(spring_step(v["bounce"], v["response"], ms / 1000 * i / 32), 4) for i in range(33)]
    points[0], points[-1] = 0, 1
    return f"linear({', '.join(num(p) for p in points)})", f"{ms}ms"


class Css:
    """网页：CSS 自定义属性（--co-*）加 Tailwind v4 主题。dp/sp 为 CSS 像素，字号写成 rem。"""
    KEYS = ("color", "type", "radius", "switch", "button", "dialog", "popupMenu", "list", "emptyState", "topBar", "panel", "checkbox", "chip",
            "segment", "seekBar", "input", "progress", "snackBar", "toolTip", "tabLayout", "floatingNavBar", "searchBar", "choice", "adaptive",
            "picker", "dateTimePicker", "motion", "touchMotion", "layout", "desktop", "toast", "floating", "drag", "chart", "icon", "showcase")
    # shadcn 语义名 -> 本库颜色；Tailwind 工具类（bg-card、text-muted-foreground）由此得到 ColorOS 外观
    SHADCN = {"background": "bg", "foreground": "label1", "card": "card", "card-foreground": "label1", "popover": "surface-top",
              "popover-foreground": "label1", "primary": "primary", "primary-foreground": "on-primary", "secondary": "fill-solid",
              "secondary-foreground": "label1", "muted": "fill8", "muted-foreground": "label2", "accent": "hover", "accent-foreground": "label1",
              "destructive": "error", "border": "divider", "input": "fill8", "ring": "primary"}

    def __init__(self):
        self.light, self.dark, self.theme = [], [], []

    def value(self, v, font=False):
        if isinstance(v, bool):
            return None
        if isinstance(v, (int, float)):
            return num(v)
        if v.startswith("#"):
            return css_color(v)
        if v.startswith("blend:"):
            return CSS_BLEND[v[6:]]
        m = UNIT.match(v)
        if not m:
            return None
        n, unit = float(m.group(1)), m.group(2)
        if unit == "ms":
            return f"{num(n)}ms"
        if unit == "sp" or font:
            return f"{num(n / 16)}rem"
        return f"{num(n)}px"

    def walk(self, path, v):
        name = "--co-" + "-".join(kebab(p) for p in path)
        if is_spring(v):
            ease, ms = spring_css(v)
            self.light += [f"{name}-ease: {ease};", f"{name}-duration: {ms};"]
        elif is_curve(v):
            self.light.append(f"{name}: cubic-bezier({num(v['x1'])}, {num(v['y1'])}, {num(v['x2'])}, {num(v['y2'])});")
        elif is_type(v):
            self.light += [f"{name}: {self.value(v['size'])};", f"{name}-line: {self.value(v['lineHeight'])};", f"{name}-weight: {v['weight']};"]
        elif is_themed(v):
            a, b = self.value(v["light"]), self.value(v["dark"])
            if a is not None:
                self.light.append(f"{name}: {a};")
                self.dark.append(f"{name}: {b};")
        elif is_polynomial(v):
            return
        elif isinstance(v, dict):
            for k, child in v.items():
                if not k.startswith("$"):
                    self.walk(path + [k], child)
        else:
            x = self.value(v, font=path[-1].endswith("Size") and "text" in path[-1].lower())
            if x is not None:
                self.light.append(f"{name}: {x};")

    def emit(self, tree):
        readability = tree["readability"]
        for k in self.KEYS:
            self.walk([k], tree[k] | readability["input"] if k == "input" else tree[k])
        for k in tree["color"]:
            n = kebab(k)
            self.theme.append(f"--color-{n}: var(--co-color-{n});")
        for k, target in self.SHADCN.items():
            self.theme.append(f"--color-{k}: var(--co-color-{target});")
        for i in range(1, 6):
            self.theme.append(f"--color-chart-{i}: var(--co-chart-category{i});")
        for group in ("type", "desktop"):
            for k, v in tree[group].items():
                if is_type(v):
                    n = kebab(k) if group == "type" else "pc-" + kebab(k)
                    base = f"--co-{group}-{kebab(k)}"
                    self.theme += [f"--text-{n}: var({base});", f"--text-{n}--line-height: var({base}-line);", f"--text-{n}--font-weight: var({base}-weight);"]
        for k, v in tree["radius"].items():
            if isinstance(v, str):
                self.theme.append(f"--radius-{kebab(k)}: var(--co-radius-{kebab(k)});")
        for k in ("medium", "expanded", "wide"):
            self.theme += [f"--breakpoint-{k}: {num(float(UNIT.match(tree['layout'][k]).group(1)) / 16)}rem;", f"--container-{k}: {num(float(UNIT.match(tree['layout'][k]).group(1)) / 16)}rem;"]
        for k in ("contentMax", "readingMax", "workspaceMax"):
            self.theme.append(f"--container-{kebab(k[:-3])}: var(--co-layout-{kebab(k)});")
        for group in ("spatial", "effects"):
            for k in tree["motion"][group]:
                if not k.startswith("$"):
                    self.theme.append(f"--ease-{group}-{k}: var(--co-motion-{group}-{k}-ease);")
        for k in tree["motion"]["easing"]:
            if not k.startswith("$"):
                self.theme.append(f"--ease-{k}: var(--co-motion-easing-{k});")
        self.theme.append("--shadow-floating: 0 var(--co-floating-shadow-y) var(--co-floating-shadow-blur) rgb(0 0 0 / var(--co-floating-shadow-alpha));")
        pad = "\n  "
        themes = []
        for name, roles in tree["themeColor"].items():
            if name.startswith("$"):
                continue
            if name in readability["primaryText"]:
                roles = roles | {"primaryText": readability["primaryText"][name]}
            if name in ("orange", "singleFirst", "singleSecond", "singleThird", "singleFourth", "singleTenth"):
                roles = roles | {"onPrimary": readability["onPrimary"]}
            for mode, selector in (("light", f'[data-theme-color="{kebab(name)}"]'), ("dark", f'.dark[data-theme-color="{kebab(name)}"], .dark [data-theme-color="{kebab(name)}"]')):
                rows = pad.join(f"--co-color-{kebab(r)}: {css_color(v[mode])};" for r, v in roles.items())
                themes.append(f"{selector} {{{pad}{rows}\n}}")
        return "\n".join([
            f"/* {HEADER} */",
            "/* 弹簧烘成 linear() 曲线（-ease）与时长（-duration）；亮色在 :root，暗色在 .dark；主题色用 data-theme-color 切换。 */",
            f":root {{{pad}color-scheme: light;{pad}{pad.join(self.light)}\n}}",
            f".dark {{{pad}color-scheme: dark;{pad}{pad.join(self.dark)}\n}}",
            *themes,
            f"@theme inline {{{pad}{pad.join(self.theme)}\n}}", ""])


class Python(Lang):
    """桌面（PySide6）：dp/sp 为 Qt 逻辑像素，颜色为 #AARRGGBB（QColor 可直接解析）。"""
    def int_(self, v): return str(v)
    def float_(self, v): return repr(float(v))
    def string(self, v): return json.dumps(v, ensure_ascii=False)
    def color(self, h): return f"'#{h[2:]}'"
    def blend(self, n): return f"'{n}'"
    def dp(self, n): return num(n)
    def sp(self, n): return num(n)
    def px(self, n): return num(n)
    def ms(self, n): return str(int(float(n)))
    def themed(self, a, b): return f"Themed({a}, {b})"
    def spring(self, b, r): return f"Spring({float(b)!r}, {float(r)!r})"
    def type_(self, v): return f"TypeStyle({self.leaf(v['size'])}, {self.leaf(v['lineHeight'])}, {v['weight']})"
    def curve(self, a, b, c, d): return f"Curve({float(a)!r}, {float(b)!r}, {float(c)!r}, {float(d)!r})"
    def floats(self, a): return repr(tuple(float(x) for x in a))
    def polynomial(self, a): return self.floats(a)

    def leaf(self, v):
        return repr(v) if isinstance(v, bool) else super().leaf(v)

    def emit(self, tree):
        out = [f"# {HEADER}", "from .runtime import Curve, Spring, Themed, TypeStyle", "", "", "class CoTokens:"]
        self._obj(tree, out, 1)
        return "\n".join(out) + "\n"

    def _obj(self, node, out, depth):
        pad = "    " * depth
        for k, v in node.items():
            if k.startswith("$"):
                continue
            key = k + "_" if keyword.iskeyword(k) else k
            if isinstance(v, dict) and not is_leaf_dict(v):
                out.append(f"{pad}class {key}:")
                self._obj(v, out, depth + 1)
            else:
                out.append(f"{pad}{key} = {self.leaf(v)}")


class Penpot:
    """Penpot 可导入的多集合 DTCG 文件：core 放不分亮暗的值，mode/light 与 mode/dark 由主题切换。
    Penpot 没有时长、弹簧、缓动、混合模式、浮点数组和物理像素类型，这些值不导出。"""

    def __init__(self):
        self.sets = {"core": {}, "mode/light": {}, "mode/dark": {}}

    @staticmethod
    def color(s):
        return css_color(s)

    def token(self, path, v):
        if isinstance(v, (bool, list)):
            return None
        if isinstance(v, (int, float)):
            return {"$type": "number", "$value": num(v)}
        if v.startswith("#"):
            return {"$type": "color", "$value": self.color(v)}
        m = UNIT.fullmatch(v)
        if not m or m.group(2) not in ("dp", "sp"):
            return None
        key = path[-1].lower()
        kind = "borderRadius" if path[0] == "radius" or "radius" in key else "fontSizes" if m.group(2) == "sp" else "dimension"
        return {"$type": kind, "$value": f"{num(m.group(1))}px"}

    def put(self, name, path, token):
        if token is None:
            return
        node = self.sets[name]
        for part in path[:-1]:
            node = node.setdefault(part, {})
        node[path[-1]] = token

    def walk(self, path, v):
        if is_spring(v) or is_curve(v) or is_polynomial(v):
            return
        if is_type(v):
            size, line = (float(UNIT.match(v[k]).group(1)) for k in ("size", "lineHeight"))
            value = {"fontSize": f"{num(size)}px", "fontWeight": str(v["weight"]), "lineHeight": num(round(line / size, 4))}
            self.put("core", path, {"$type": "typography", "$value": value})
        elif is_themed(v):
            self.put("mode/light", path, self.token(path, v["light"]))
            self.put("mode/dark", path, self.token(path, v["dark"]))
        elif isinstance(v, dict):
            for k, child in v.items():
                if not k.startswith("$"):
                    self.walk(path + [k], child)
        else:
            self.put("core", path, self.token(path, v))

    def emit(self, tree):
        for k, v in tree.items():
            if k.startswith("$") or k in ("meta", "motion", "spotlight", "touchMotion"):
                continue
            self.walk([k], v)
        f = tree["floating"]
        for mode in ("light", "dark"):
            alpha = round(f["shadowAlpha"][mode] * 255)
            self.put(f"mode/{mode}", ["elevation", "floating"], {"$type": "shadow", "$value": [{
                "offsetX": "0px", "offsetY": f"{num(UNIT.match(f['shadowY']).group(1))}px", "blur": f"{num(UNIT.match(f['shadowBlur']).group(1))}px",
                "spread": "0px", "color": f"#000000{alpha:02x}", "inset": False}]})
        themes = [{"id": f"6f0c1f5e-17c0-4a17-9c17-0000000000{i:02d}", "name": label, "group": "外观", "description": "", "isSource": False,
                   "selectedTokenSets": {"core": "enabled", f"mode/{mode}": "enabled"}}
                  for i, (mode, label) in enumerate((("light", "浅色"), ("dark", "深色")), 1)]
        out = {**self.sets, "$themes": themes,
               "$metadata": {"tokenSetOrder": list(self.sets), "activeThemes": ["外观/浅色"], "activeSets": ["core", "mode/light"]}}
        return json.dumps(out, ensure_ascii=False, indent=2) + "\n"


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    tree = json.loads(SRC.read_text(encoding="utf-8"))
    outputs = {OUT_KIT: KitKotlin().emit(tree), OUT_BRIDGE: BridgeKotlin().emit(tree), OUT_DART: Dart().emit(tree),
               OUT_TS: TypeScript().emit(tree), OUT_DTCG: json.dumps(dtcg_node(tree), ensure_ascii=False, indent=2) + "\n",
               OUT_CSS: Css().emit(tree), OUT_PY: Python().emit(tree), OUT_PENPOT: Penpot().emit(tree)}
    check = "--check" in sys.argv
    stale = []
    for path, text in outputs.items():
        if check:
            if not path.exists() or path.read_text(encoding="utf-8") != text:
                stale.append(path)
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(text, encoding="utf-8", newline="\n")
            print(f"已生成 {path.relative_to(ROOT)}")
    if stale:
        print("生成物与 tokens 不一致，运行 python tools/gen_tokens.py：", *[str(p.relative_to(ROOT)) for p in stale], sep="\n  ")
        sys.exit(1)


if __name__ == "__main__":
    main()
