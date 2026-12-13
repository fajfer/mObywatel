# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import re
import unittest


FIXTURE = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"
OUTLINE_DECLARATION = re.compile(
    r"(?:^|;)\s*(outline(?:-(?:style|color|width))?)\s*:\s*([^;]+)", re.I,
)
INVISIBLE_COMPONENT = re.compile(r"(?:none|transparent|[+-]?(?:0+(?:\.0*)?|\.0+)(?:px|rem|em)?)", re.I)


def hides_outline(declarations):
    for prop, value in OUTLINE_DECLARATION.findall(declarations):
        value = re.sub(r"\s*!\s*important\s*$", "", value, flags=re.I).strip()
        # The shorthand components may appear in any order. Keep simple color
        # functions intact so zero channels are not mistaken for zero width.
        # https://www.w3.org/TR/css-ui-4/#outline
        parts = re.findall(r"[\w-]+\([^()]*\)|\S+", value) if prop.lower() == "outline" else [value]
        if any(INVISIBLE_COMPONENT.fullmatch(part) for part in parts):
            return True
    return False


class NeutralHelpOutlineOverridesTests(unittest.TestCase):
    def test_specialized_focus_rules_do_not_hide_the_outline(self):
        html = FIXTURE.read_text(encoding="utf-8")
        styles = re.search(r"<style>(.*?)</style>", html, re.S).group(1)
        for selector, declarations in re.findall(r"([^{}]+)\{([^{}]*)\}", styles):
            if re.search(r":focus(?:-visible|-within)?\b", selector):
                with self.subTest(selector=selector.strip()):
                    self.assertFalse(hides_outline(declarations), "a focus rule must not hide its outline")

    def test_hidden_components_are_detected_in_each_shorthand_order(self):
        for value in ("0px solid currentColor", "solid 0px currentColor", "solid currentColor 0px"):
            with self.subTest(value=value):
                self.assertTrue(hides_outline("outline: " + value))
        self.assertTrue(hides_outline("outline: solid 3px transparent !important"))
        self.assertTrue(hides_outline("outline-width: 0.0em; outline-offset: 3px"))

    def test_zero_color_channels_and_zero_offset_do_not_hide_an_outline(self):
        self.assertFalse(hides_outline("outline: solid rgb(0 0 0) 3px; outline-offset: 0"))
        self.assertFalse(hides_outline("outline-color: Highlight; outline-offset: 0"))
