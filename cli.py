"""Punto único de composición y entrada por línea de comandos."""

from __future__ import annotations

import logging
import os
import sys
from pathlib import Path

from discord_notifier import ConsoleNotifier, DiscordWebhookNotifier
from http_client import HttpSettingsFetcher
from models import Notifier, SourceConfig
from monitor import MonitorRunner
from snapshot_store import FileSnapshotStore

DEFAULT_SOURCES: tuple[SourceConfig, ...] = (
    SourceConfig(
        name="PCDesktopClient",
        url="https://clientsettingscdn.roblox.com/v2/settings/application/PCDesktopClient",
    ),
    SourceConfig(
        name="AndroidApp",
        url="https://clientsettingscdn.roblox.com/v2/settings/application/AndroidApp",
    ),
)


def _parse_keywords(raw: str) -> tuple[str, ...]:
    return tuple(item.strip() for item in raw.split(",") if item.strip())


def _build_notifier(webhook_url: str) -> Notifier:
    if webhook_url:
        return DiscordWebhookNotifier(webhook_url)
    return ConsoleNotifier()


def main() -> int:
    logging.basicConfig(level=logging.INFO, format="%(levelname)s: %(message)s")

    snapshot_dir = Path(os.environ.get("SNAPSHOT_DIR", "snapshots"))
    webhook_url = os.environ.get("DISCORD_WEBHOOK_URL", "").strip()
    keywords = _parse_keywords(os.environ.get("FILTER_KEYWORDS", ""))

    runner = MonitorRunner(
        fetcher=HttpSettingsFetcher(),
        store=FileSnapshotStore(snapshot_dir),
        notifier=_build_notifier(webhook_url),
        keywords=keywords,
    )
    summary = runner.run(DEFAULT_SOURCES)

    for result in summary.results:
        if result.is_baseline:
            print(f"[{result.source_name}] Snapshot inicial guardado.")
        elif result.has_changes:
            print(f"[{result.source_name}] {result.total_changes} cambio(s) detectado(s).")
        else:
            print(f"[{result.source_name}] Sin cambios.")

    if summary.failures:
        for failure in summary.failures:
            print(f"ERROR: {failure}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
