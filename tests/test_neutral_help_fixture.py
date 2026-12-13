# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Static fragment-navigation checks for the neutral Help fixture."""

import re
import unittest
from collections import defaultdict
from html.parser import HTMLParser
from pathlib import Path


class FixtureParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.targets = defaultdict(list)
        self.fragments = []
        self.navigation_order = []
        self.disclosures = []

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        if tag == "details":
            self.disclosures.append((values.get("name"), "open" in values))
        if "id" in values:
            self.targets[values["id"]].append((tag, values.get("tabindex")))
        href = values.get("href")
        if tag == "a" and href and href.startswith("#"):
            self.fragments.append(href[1:])
            self.navigation_order.append(href)
        elif tag == "summary":
            self.navigation_order.append("summary")


class NeutralHelpFixtureTests(unittest.TestCase):
    def setUp(self):
        fixture = (
            Path(__file__).resolve().parents[1]
            / "docs" / "audits" / "fixtures" / "neutral-help-accordion.html"
        )
        self.html = fixture.read_text(encoding="utf-8")

    def test_fragment_links_target_unique_focusable_headings(self):
        parsed = FixtureParser()
        parsed.feed(self.html)
        parsed.close()
        self.assertEqual(parsed.fragments, ["tematy", "poczatek"])
        self.assertEqual(parsed.navigation_order, ["#tematy", "summary", "summary", "#poczatek"])
        self.assertEqual(parsed.targets["tematy"], [("h2", "-1")])
        self.assertEqual(parsed.targets["poczatek"], [("h1", "-1")])


    def test_heading_outline_has_one_page_title_then_the_topics_section(self):
        class HeadingParser(HTMLParser):
            def __init__(self):
                super().__init__()
                self.headings = []

            def handle_starttag(self, tag, attrs):
                if tag in {"h1", "h2", "h3", "h4", "h5", "h6"}:
                    self.headings.append((tag, dict(attrs).get("id")))

        parser = HeadingParser()
        parser.feed(self.html)
        parser.close()
        self.assertEqual(
            parser.headings, [("h1", "poczatek"), ("h2", "tematy")],
            "The page and its topics must have a clear two-level outline.",
        )

    def test_expandable_topic_labels_identify_their_subjects(self):
        labels = re.findall(r"<summary>([^<]+)</summary>", self.html)
        self.assertEqual(labels, [
            "Rozmiar czcionki (temat A)",
            "Nawigacja klawiaturą (temat B)",
        ])

    def test_topics_share_one_disclosure_group_and_start_closed(self):
        parsed = FixtureParser()
        parsed.feed(self.html)
        parsed.close()
        self.assertEqual(
            parsed.disclosures,
            [("pomoc", False), ("pomoc", False)],
            "Both topics must share one native group and start collapsed.",
        )

    def test_keyboard_hint_is_visible_before_the_disclosures(self):
        heading = re.search(r'<h2 id="tematy"[^>]*>[^<]+</h2>', self.html)
        self.assertIsNotNone(heading)
        first_details = self.html.index("<details", heading.end())
        hint = self.html[heading.end():first_details]
        self.assertEqual(re.findall(r"<kbd>([^<]+)</kbd>", hint), ["Tab", "Shift+Tab", "Enter", "Spacja"])
        self.assertIn("do poprzedniej", hint)
        self.assertIn("zamyka poprzedni", hint)

    def test_mobile_viewport_does_not_limit_zoom(self):
        class ViewportParser(HTMLParser):
            def __init__(self):
                super().__init__()
                self.values = []

            def handle_starttag(self, tag, attrs):
                values = dict(attrs)
                if tag == "meta" and values.get("name", "").strip().lower() == "viewport":
                    self.values.append(values.get("content", ""))

        parsed = ViewportParser()
        parsed.feed(self.html)
        parsed.close()
        self.assertEqual(len(parsed.values), 1)
        directives = {}
        for directive in re.split(r"[,;]", parsed.values[0]):
            key, separator, value = directive.partition("=")
            if separator:
                key = key.strip().lower()
                self.assertNotIn(key, directives, "Viewport directives must be unambiguous.")
                directives[key] = value.strip().lower()
        self.assertEqual(directives.get("width"), "device-width")
        self.assertNotIn(directives.get("user-scalable"), {"no", "0"})
        self.assertNotIn("maximum-scale", directives, "The demo should not cap zoom.")

    def test_help_landmarks_and_document_language(self):
        class LandmarkParser(HTMLParser):
            def __init__(self):
                super().__init__()
                self.languages = []
                self.main_labels = []
                self.sections = []

            def handle_starttag(self, tag, attrs):
                values = dict(attrs)
                if tag == "html":
                    self.languages.append(values.get("lang"))
                elif tag == "main":
                    self.main_labels.append(values.get("aria-labelledby", "").split())
                elif tag == "section":
                    self.sections.append(values.get("aria-labelledby", "").split())

        parsed = LandmarkParser()
        parsed.feed(self.html)
        parsed.close()
        self.assertEqual(parsed.languages, ["pl"])
        self.assertEqual(parsed.main_labels, [["poczatek"]])
        self.assertEqual(parsed.sections, [["tematy"]])

    def test_both_color_schemes_keep_text_links_and_focus_visible(self):
        css = re.search(r"<style>(.*?)</style>", self.html, re.S).group(1)
        palettes = re.findall(r":root\s*\{([^}]+)\}", css)
        self.assertEqual(len(palettes), 2)
        self.assertRegex(css, r"@media\s*\(prefers-color-scheme:\s*dark\)\s*\{\s*:root")
        self.assertRegex(css, r"a\s*\{\s*color:\s*var\(--link\)")
        self.assertRegex(css, r"body\s*\{[^}]*color:\s*var\(--ink\);[^}]*background:\s*var\(--surface\)")
        self.assertRegex(css, r":focus-visible\s*\{[^}]*outline:\s*3px solid currentColor")

        def luminance(rgb):
            srgb = [int(rgb[i:i+2], 16) / 255 for i in (0, 2, 4)]
            linear = [v / 12.92 if v <= 0.04045 else ((v + 0.055) / 1.055) ** 2.4 for v in srgb]
            return sum(channel * weight for channel, weight in zip(linear, (0.2126, 0.7152, 0.0722)))

        for palette in palettes:
            colors = dict(re.findall(r"--(surface|ink|link):\s*#([0-9a-fA-F]{6})\b", palette))
            self.assertEqual(set(colors), {"surface", "ink", "link"})
            background = luminance(colors["surface"])
            for component in ("ink", "link"):
                with self.subTest(component=component, surface=colors["surface"]):
                    foreground = luminance(colors[component])
                    contrast = (max(foreground, background) + 0.05) / (min(foreground, background) + 0.05)
                    self.assertGreaterEqual(contrast, 4.5)

    def test_link_list_labels_distinguish_both_destinations(self):
        # Native names must still make sense when read outside surrounding prose.
        links = re.findall(r"<a\b([^>]*)>([^<]*)</a>", self.html)
        self.assertEqual(len(links), 2)
        expected = [
            ("tematy", "Przejdź do tematów"),
            ("poczatek", "Wróć na początek strony"),
        ]
        for (attrs, label), (target, expected_label) in zip(links, expected, strict=True):
            with self.subTest(target=target):
                self.assertIn(f'href="#{target}"', attrs)
                self.assertNotRegex(attrs, r"\baria-(?:label|labelledby)\b")
                self.assertEqual(" ".join(label.split()), expected_label)
