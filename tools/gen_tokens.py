"""由 tokens/coloros17.json 生成 Kotlin（Compose / 材质桥）、Dart 与 TypeScript 的 token 代码。

用法：python tools/gen_tokens.py          生成
      python tools/gen_tokens.py --check  只校验生成物与 JSON 一致（不一致退出码 1）

值的写法见 JSON 顶部 $comment。叶子值可以是 {light, dark}；{bounce, response} 是弹簧；
{size, lineHeight, weight} 是字体档位；{x1, y1, x2, y2} 是三次贝塞尔缓动（同 DTCG cubicBezier）；
数字列表是浮点数组。以 $ 开头的键是注释，跳过。
"""
import json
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


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    tree = json.loads(SRC.read_text(encoding="utf-8"))
    outputs = {OUT_KIT: KitKotlin().emit(tree), OUT_BRIDGE: BridgeKotlin().emit(tree), OUT_DART: Dart().emit(tree),
               OUT_TS: TypeScript().emit(tree), OUT_DTCG: json.dumps(dtcg_node(tree), ensure_ascii=False, indent=2) + "\n"}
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
