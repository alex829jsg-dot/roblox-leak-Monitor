"""Adaptador HTTP para descargar y validar configuraciones JSON públicas."""

from __future__ import annotations

import json
import urllib.error
import urllib.request
from typing import Any

from models import MonitorError, SourceConfig


def _normalize_settings(payload: Any, source_name: str) -> dict[str, str]:
    """Valida el borde JSON y acepta formato Roblox CDN o diccionario plano."""
    if not isinstance(payload, dict):
        raise MonitorError(
            f"Respuesta inválida en '{source_name}': se esperaba un objeto JSON.",
            context=f"tipo recibido: {type(payload).__name__}",
        )

    raw_map: Any = payload.get("applicationSettings", payload)
    if not isinstance(raw_map, dict):
        raise MonitorError(
            f"El campo 'applicationSettings' en '{source_name}' no es un objeto.",
            context=f"tipo recibido: {type(raw_map).__name__}",
        )

    return {str(k): _stringify(v) for k, v in raw_map.items()}


def _stringify(value: Any) -> str:
    if isinstance(value, (dict, list)):
        return json.dumps(value, ensure_ascii=False, sort_keys=True)
    if isinstance(value, bool):
        return "true" if value else "false"
    return "" if value is None else str(value)


class HttpSettingsFetcher:
    """Descarga JSON público con timeout y reintentos explícitos."""

    def __init__(self, user_agent: str = "roblox-leak-monitor/1.0") -> None:
        self._user_agent = user_agent

    def fetch(self, source: SourceConfig) -> dict[str, str]:
        last_error: Exception | None = None
        attempts = max(1, source.max_retries + 1)

        for _ in range(attempts):
            try:
                raw_text = self._request_text(source.url, source.timeout_seconds)
                payload = json.loads(raw_text)
                return _normalize_settings(payload, source.name)
            except MonitorError:
                raise
            except (urllib.error.URLError, TimeoutError, OSError, json.JSONDecodeError) as exc:
                last_error = exc

        raise MonitorError(
            f"No se pudo descargar la fuente '{source.name}' tras {attempts} intentos.",
            context=repr(last_error),
        )

    def _request_text(self, url: str, timeout: float) -> str:
        req = urllib.request.Request(
            url,
            headers={"User-Agent": self._user_agent, "Accept": "application/json"},
            method="GET",
        )
        with urllib.request.urlopen(req, timeout=timeout) as response:
            status = getattr(response, "status", 200)
            if status < 200 or status >= 300:
                raise MonitorError(
                    f"Respuesta HTTP inesperada ({status}) al consultar {url}.",
                    context=f"status={status}",
                )
            return response.read().decode("utf-8")
