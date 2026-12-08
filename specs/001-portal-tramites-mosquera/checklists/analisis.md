# Análisis de consistencia (`/speckit-analyze`)

**Fecha**: 2026-12-08 · **Artefactos**: [spec.md](../spec.md), [plan.md](../plan.md),
[tasks.md](../tasks.md), [data-model.md](../data-model.md) y la
[constitución](../../../.specify/memory/constitution.md) v1.0.0.

El análisis se ejecutó sobre el prototipo ya implementado. Es de solo lectura: las correcciones se
aplicaron después, con aprobación del líder técnico, y se registraron como tareas T041 a T045.

## Hallazgos

| ID | Categoría | Severidad | Ubicación | Hallazgo | Corrección aplicada |
|---|---|---|---|---|---|
| C1 | Constitución | CRÍTICA | Constitución, "Puertas de integración"; `pom.xml`; CI | La compuerta de "formato y análisis estático" no estaba conectada al build ni a CI. El agente la omitió. | T041: spring-javaformat, `-Xlint:all` con advertencias como error y oxlint dentro de `./mvnw verify`. Al activarlas detectaron 40 archivos con formato distinto y un *cast* redundante. |
| C2 | Constitución | ALTA | spec.md, encabezado | La spec seguía en "Borrador" aunque fue aprobada e implementada (principio I). | Estado actualizado: aprobada por negocio y líder técnico. |
| C3 | Constitución | MEDIA | plan.md, Constitution Check | Se justificaba la interfaz `AlmacenamientoAnexos` con "dos implementaciones reales", pero solo existe la local (principio V). | Registrada como desviación justificada en Complexity Tracking. Ahora también la usa la prueba de atomicidad. |
| C4 | Constitución | MEDIA | BITACORA_IA.md | El consumo de IA de cada sesión no tiene cifras; queda "Reporte de uso del día" (principio VI). | Resuelto después del análisis: costo real registrado en la bitácora (una licencia Copilot Business de USD 19 al mes). El reporte no separa el consumo por HT; se documentó como limitación y mejora. |
| I1 | Inconsistencia | MEDIA | tasks.md T010 | La tarea cita `SpaController.java`, reemplazado por `SpaConfig.java`. | Ruta corregida. |
| G1 | Cobertura | MEDIA | spec.md, casos de borde | "Falla el almacenamiento de un anexo a mitad de la radicación" no tenía prueba. | T042: `RadicacionAtomicaIT`. |
| G2 | Cobertura | MEDIA | spec.md NFR-005 | La accesibilidad no tenía un criterio verificable en las tareas. | Documentado en PRUEBAS.md: etiquetas verificadas por las pruebas, revisión manual y auditoría automatizada antes de producción. |
| G3 | Cobertura | BAJA | tasks.md | Pruebas sin tarea: `RecorridoHttpIT`, `EntregaSpaIT`. | T043 y T044. |
| G4 | Cobertura | BAJA | spec.md SC-001, NFR-006 | Usabilidad (< 5 min) y compatibilidad de navegadores solo se verifican manualmente. | Aceptado para el prototipo; prueba con usuarios antes de producción. |
| D1 | Constitución | BAJA | Dockerfile, docker-compose.yml | Imágenes con etiquetas flotantes (`17-alpine`, `3.9`, `17-jre`); la constitución pide versiones fijadas. | T045: `postgres:17.12-alpine`, `maven:3.9.16-eclipse-temurin-17` y `eclipse-temurin:17.0.21.1_2-jre`. |

## Cobertura

| Métrica | Valor |
|---|---|
| Requisitos funcionales | 32 |
| Requisitos con al menos una tarea | 32 (100 %) |
| Criterios de éxito con trabajo construible cubiertos | SC-002 a SC-010; SC-001 es verificación manual |
| Reglas del trámite con prueba del caso válido y del rechazado | 16 de 16 ([REGLAS.md](../../../Desafio-B/docs/REGLAS.md)) |
| Ambigüedades sin resolver | 0 (NFR-008 se difiere explícitamente a producción) |
| Duplicaciones | 0 |
| Hallazgos críticos abiertos | 0 |

## Lección

El hallazgo C1 muestra para qué sirve el paso de análisis: el agente cumplió la funcionalidad, pero
omitió una compuerta que la constitución exigía. Las pruebas no lo detectan porque no fallan cuando
la compuerta falta. Solo una revisión de los artefactos contra la constitución lo hace visible.
