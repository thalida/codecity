"""Comparing the manifest's ISO strings, and counting their days."""

from __future__ import annotations

import unittest

from api.utils.dates import epoch_day, max_iso, min_iso


class DateUtilTests(unittest.TestCase):
    def test_min_iso_picks_earliest(self) -> None:
        self.assertEqual(min_iso("2024-03-01", "2026-06-01"), "2024-03-01")
        self.assertEqual(min_iso("2026-06-01", "2024-03-01"), "2024-03-01")

    def test_max_iso_picks_latest(self) -> None:
        self.assertEqual(max_iso("2024-03-01", "2026-06-01"), "2026-06-01")
        self.assertEqual(max_iso("2026-06-01", "2024-03-01"), "2026-06-01")

    def test_none_operands_are_ignored(self) -> None:
        self.assertEqual(min_iso(None, "2024-03-01"), "2024-03-01")
        self.assertEqual(min_iso("2024-03-01", None), "2024-03-01")
        self.assertEqual(max_iso(None, "2026-06-01"), "2026-06-01")
        self.assertEqual(max_iso("2026-06-01", None), "2026-06-01")

    def test_both_none_returns_none(self) -> None:
        self.assertIsNone(min_iso(None, None))
        self.assertIsNone(max_iso(None, None))

    def test_epoch_day_counts_whole_days_since_1970(self) -> None:
        self.assertEqual(epoch_day("1970-01-01T23:59:59Z"), 0)
        self.assertEqual(epoch_day("2024-03-01T00:00:00Z"), 19783)


if __name__ == "__main__":
    unittest.main()
