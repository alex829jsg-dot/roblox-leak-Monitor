"""Caso de uso principal: ejecutar monitoreo y alertar solo si hay cambios."""

from __future__ import annotations

import logging
from collections.abc import Sequence

from differ import compute_diff, filter_by_keywords
from models import (
    DiffResult,
    MonitorError,
    Notifier,
    RunSummary,
    SettingsFetcher,
    SnapshotStore,
    SourceConfig,
)

LOGGER = logging.getLogger(__name__)


class MonitorRunner:
    """Orquesta descarga, comparación, persistencia y notificación."""

    def __init__(
        self,
        fetcher: SettingsFetcher,
        store: SnapshotStore,
        notifier: Notifier,
        keywords: tuple[str, ...] = (),
    ) -> None:
        self._fetcher = fetcher
        self._store = store
        self._notifier = notifier
        self._keywords = keywords

    def run(self, sources: Sequence[SourceConfig]) -> RunSummary:
        results: list[DiffResult] = []
        failures: list[str] = []

        for source in sources:
            outcome = self._process_source(source)
            if isinstance(outcome, str):
                failures.append(outcome)
            else:
                results.append(outcome)

        return RunSummary(results=tuple(results), failures=tuple(failures))

    def _process_source(self, source: SourceConfig) -> DiffResult | str:
        try:
            current = self._fetcher.fetch(source)
            previous = self._store.load(source.name)
            diff = compute_diff(source.name, previous, current)
            self._store.save(source.name, current)

            filtered = filter_by_keywords(diff, self._keywords)
            if not filtered.is_baseline and filtered.has_changes:
                self._notifier.notify(filtered)
            return filtered
        except MonitorError as exc:
            LOGGER.error("Fallo en %s: %s (%s)", source.name, exc, exc.context)
            return f"{source.name}: {exc}"
