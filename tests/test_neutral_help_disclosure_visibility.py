# SPDX-FileCopyrightText: 2026 bartoszruta26-droid
# SPDX-License-Identifier: CC0-1.0

"""Guard the native Help controls against suppression by wrapper markup."""

import unittest
from html.parser import HTMLParser
from pathlib import Path


class ControlVisibility(HTMLParser):
    void = frozenset("area base br col embed hr img input link meta param source track wbr".split())

    def __init__(self):
        super().__init__()
        self.parents = []
        self.summary_blockers = []
        self.fragment_blockers = []

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        blocker = (
            "hidden" in values or "inert" in values
            or (values.get("aria-hidden") or "").strip().lower() == "true"
        )
        inherited = self.parents[-1][1] if self.parents else False
        if tag == "summary":
            self.summary_blockers.append(blocker or inherited)
        target = values.get("href") or ""
        if tag == "a" and target.startswith("#"):
            self.fragment_blockers.append((target, blocker or inherited))
        if tag not in self.void:
            self.parents.append((tag, blocker or inherited))

    def handle_endtag(self, tag):
        for index in range(len(self.parents) - 1, -1, -1):
            if self.parents[index][0] == tag:
                del self.parents[index:]
                break


class NeutralHelpVisibilityTests(unittest.TestCase):
    def test_both_summary_controls_remain_exposed_when_topics_start_closed(self):
        root = Path(__file__).resolve().parents[1]
        source = root / "docs/audits/fixtures/neutral-help-accordion.html"
        parser = ControlVisibility()
        parser.feed(source.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(
            parser.summary_blockers, [False, False],
            "A closed topic may conceal its content, not its disclosure control.",
        )

    def test_fragment_links_are_not_hidden_by_ancestor_markup(self):
        root = Path(__file__).resolve().parents[1]
        source = root / "docs/audits/fixtures/neutral-help-accordion.html"
        parser = ControlVisibility()
        parser.feed(source.read_text(encoding="utf-8"))
        parser.close()
        self.assertEqual(
            parser.fragment_blockers, [("#tematy", False), ("#poczatek", False)],
            "In-page shortcuts must remain exposed, including their wrappers.",
        )
