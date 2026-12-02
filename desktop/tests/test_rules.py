import json
from pathlib import Path

import pytest

from coloros_desktop import rules
from coloros_desktop.motion import SPECS

DATA = json.loads((Path(__file__).parents[2] / "spec/fixtures/cross-platform.json").read_text(encoding="utf-8"))


def rect(v):
    return rules.Rect(*v)


@pytest.mark.parametrize("case", DATA["floating"], ids=lambda c: c["name"])
def test_floating(case):
    w, h = case["content"]
    got = rules.place(rect(case["anchor"]), w, h, rect(case["bounds"]), rules.Side(case["side"]), rules.Align(case["align"]))
    want = case["expect"]
    assert (got.x, got.y, got.side.value, got.max_height, got.arrow, got.max_width) == pytest.approx(
        (want["x"], want["y"], want["side"], want["maxHeight"], want["arrow"], want["maxWidth"]))
    assert got.hidden == want["hidden"]


@pytest.mark.parametrize("case", DATA["hinge"], ids=lambda c: c["name"])
def test_hinge(case):
    hinge = rect(case["hinge"]) if case["hinge"] else None
    assert rules.bounds(rect(case["window"]), rect(case["anchor"]), tuple(case["margin"]), hinge) == rect(case["expect"])


@pytest.mark.parametrize("case", DATA["toastStack"], ids=lambda c: c["name"])
def test_toast_stack(case):
    got = rules.toast_slots(case["heights"], case["expanded"])
    assert [x for s in got for x in (s.offset, s.scale, s.alpha)] == pytest.approx([x for row in case["expect"] for x in row])


@pytest.mark.parametrize("case", DATA["toastDismiss"])
def test_toast_dismiss(case):
    assert rules.toast_dismisses(case["offset"], case["velocity"]) is case["expect"]


@pytest.mark.parametrize("case", DATA["autoScroll"])
def test_auto_scroll(case):
    assert rules.auto_scroll_speed(case["position"], case["extent"]) == pytest.approx(case["expect"])


@pytest.mark.parametrize("case", DATA["reorder"], ids=lambda c: c["name"])
def test_reorder(case):
    assert rules.reorder_target(case["heights"], case["from"], case["offset"]) == case["expect"]


def test_spring_settles_like_web():
    # 网页把同一弹簧烘成 linear() 曲线，时长写在 tokens.g.css 里，两边要一致
    css = (Path(__file__).parents[2] / "web/src/styles/tokens.g.css").read_text(encoding="utf-8")
    assert f"--co-snack-bar-enter-duration: {SPECS['snackIn'].settle_ms()}ms;" in css
    assert f"--co-motion-spatial-medium-duration: {SPECS['layout'].settle_ms()}ms;" in css
