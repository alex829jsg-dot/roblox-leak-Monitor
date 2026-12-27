"""Pruebas deterministas para la lógica pura de diff y filtrado."""

from __future__ import annotations

import unittest

from differ import compute_diff, filter_by_keywords


class DifferTests(unittest.TestCase):
    def test_primera_ejecucion_es_baseline_sin_cambios(self) -> None:
        result = compute_diff("PCDesktopClient", None, {"FFlagA": "true"})
        self.assertTrue(result.is_baseline)
        self.assertFalse(result.has_changes)
        self.assertEqual(result.total_changes, 0)

    def test_sin_cambios_devuelve_listas_vacias(self) -> None:
        data = {"FFlagA": "true", "FIntB": "10"}
        result = compute_diff("PCDesktopClient", data, dict(data))
        self.assertFalse(result.is_baseline)
        self.assertFalse(result.has_changes)

    def test_detecta_agregados_eliminados_y_modificados(self) -> None:
        previous = {"FFlagKeep": "true", "FFlagOld": "false", "FFlagChange": "false"}
        current = {"FFlagKeep": "true", "FFlagNew": "true", "FFlagChange": "true"}

        result = compute_diff("AndroidApp", previous, current)

        self.assertEqual([c.key for c in result.added], ["FFlagNew"])
        self.assertEqual([c.key for c in result.removed], ["FFlagOld"])
        self.assertEqual([c.key for c in result.modified], ["FFlagChange"])
        self.assertEqual(result.modified[0].old_value, "false")
        self.assertEqual(result.modified[0].new_value, "true")

    def test_filtra_por_palabras_clave_sin_distinguir_mayusculas(self) -> None:
        previous = {"FFlagOther": "false"}
        current = {
            "FFlagOther": "true",
            "FFlagSecondChancePass": "true",
        }
        diff = compute_diff("PCDesktopClient", previous, current)
        filtered = filter_by_keywords(diff, ("secondchance", "unban"))

        self.assertEqual([c.key for c in filtered.added], ["FFlagSecondChancePass"])
        self.assertEqual(filtered.modified, ())


if __name__ == "__main__":
    unittest.main()
