# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2

from pathlib import Path
import re
import unittest


FIXTURE = Path(__file__).resolve().parents[1] / "docs/audits/fixtures/neutral-help-accordion.html"


def luminance(color):
    channels = [int(color[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    linear = [c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in channels]
    return sum(c * weight for c, weight in zip(linear, (0.2126, 0.7152, 0.0722)))


def contrast(foreground, background):
    dark, light = sorted(map(luminance, (foreground, background)))
    return (light + 0.05) / (dark + 0.05)


class NeutralHelpPaletteContrastTests(unittest.TestCase):
    def test_text_and_links_contrast_with_surface_in_both_palettes(self):
        html = FIXTURE.read_text(encoding="utf-8")
        palettes = re.findall(r":root\s*\{([^{}]*)\}", html)
        self.assertEqual(len(palettes), 2)
        for theme, block in zip(("light", "dark"), palettes):
            colors = dict(re.findall(r"--(surface|ink|link):\s*#([0-9a-fA-F]{6})\b", block))
            self.assertEqual(set(colors), {"surface", "ink", "link"})
            for token in ("ink", "link"):
                with self.subTest(theme=theme, token=token):
                    self.assertGreaterEqual(contrast(colors[token], colors["surface"]), 4.5)
