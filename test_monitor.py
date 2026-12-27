"""Pruebas de integración local para MonitorRunner, almacenamiento y formato Discord."""

from __future__ import annotations

import tempfile
import unittest
from pathlib import Path

from discord_notifier import format_discord_message
from http_client import _normalize_settings
from models import DiffResult, MonitorError, SourceConfig
from monitor import MonitorRunner
from snapshot_store import FileSnapshotStore


class FakeFetcher:
    def __init__(self, responses: dict[str, dict[str, str] | Exception]) -> None:
        self._responses = responses

    def fetch(self, source: SourceConfig) -> dict[str, str]:
        item = self._responses[source.name]
        if isinstance(item, Exception):
            raise item
        return item


class FakeNotifier:
    def __init__(self) -> None:
        self.sent: list[DiffResult] = []

    def notify(self, result: DiffResult) -> None:
        self.sent.append(result)


class MonitorRunnerTests(unittest.TestCase):
    def test_baseline_guarda_snapshot_y_no_notifica(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            store = FileSnapshotStore(Path(tmp))
            notifier = FakeNotifier()
            source = SourceConfig(name="PCDesktopClient", url="https://example.invalid")
            runner = MonitorRunner(
                fetcher=FakeFetcher({"PCDesktopClient": {"FFlagA": "true"}}),
                store=store,
                notifier=notifier,
            )

            summary = runner.run([source])

            self.assertEqual(summary.failures, ())
            self.assertTrue(summary.results[0].is_baseline)
            self.assertEqual(notifier.sent, [])
            self.assertEqual(store.load("PCDesktopClient"), {"FFlagA": "true"})

    def test_notifica_solo_cuando_hay_cambios(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            store = FileSnapshotStore(Path(tmp))
            store.save("PCDesktopClient", {"FFlagA": "false"})
            notifier = FakeNotifier()
            source = SourceConfig(name="PCDesktopClient", url="https://example.invalid")
            runner = MonitorRunner(
                fetcher=FakeFetcher({"PCDesktopClient": {"FFlagA": "true", "FFlagB": "1"}}),
                store=store,
                notifier=notifier,
            )

            summary = runner.run([source])

            self.assertEqual(summary.failures, ())
            self.assertEqual(len(notifier.sent), 1)
            self.assertEqual(notifier.sent[0].total_changes, 2)

    def test_registra_fallo_si_la_red_falla(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            store = FileSnapshotStore(Path(tmp))
            notifier = FakeNotifier()
            source = SourceConfig(name="AndroidApp", url="https://example.invalid")
            runner = MonitorRunner(
                fetcher=FakeFetcher({"AndroidApp": MonitorError("Timeout de prueba")}),
                store=store,
                notifier=notifier,
            )

            summary = runner.run([source])

            self.assertEqual(len(summary.failures), 1)
            self.assertIn("AndroidApp", summary.failures[0])
            self.assertEqual(notifier.sent, [])

    def test_normaliza_formato_roblox_y_rechaza_json_invalido(self) -> None:
        normalized = _normalize_settings(
            {"applicationSettings": {"FFlagTest": True, "FIntCount": 5}},
            "PCDesktopClient",
        )
        self.assertEqual(normalized, {"FFlagTest": "true", "FIntCount": "5"})

        with self.assertRaises(MonitorError):
            _normalize_settings(["no", "es", "dict"], "PCDesktopClient")

    def test_mensaje_discord_respeta_limite_de_caracteres(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            store = FileSnapshotStore(Path(tmp))
            store.save("PCDesktopClient", {})
            notifier = FakeNotifier()
            source = SourceConfig(name="PCDesktopClient", url="https://example.invalid")
            many_flags = {f"FFlagExample_{i}": "x" * 120 for i in range(40)}
            runner = MonitorRunner(
                fetcher=FakeFetcher({"PCDesktopClient": many_flags}),
                store=store,
                notifier=notifier,
            )

            runner.run([source])
            message = format_discord_message(notifier.sent[0])

            self.assertLessEqual(len(message), 1960)
            self.assertIn("PCDesktopClient", message)


if __name__ == "__main__":
    unittest.main()
