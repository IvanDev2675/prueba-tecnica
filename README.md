# Liderazgo técnico con IA — dos retos

Solución a la prueba técnica para **Líder Técnico de IA** de Sysman S.A.S.: un plan para migrar
reglas de negocio de Oracle PL/SQL a PostgreSQL y un portal municipal de trámites construido con
IA aplicada con método. Todos los datos son ficticios.

| Reto | Qué se pidió | Qué se entrega | Empiece por |
|---|---|---|---|
| **A. Migración de Oracle PL/SQL a PostgreSQL** | Plan de diagnóstico, estrategia, piloto, uso de IA y control de costos | Plan de ejecución con diagramas | [Desafio-A/README.md](Desafio-A/README.md) |
| **B. Portal municipal de trámites y pagos (Mosquera)** | Plan y aplicación funcionando: radicación, radicado, estados, acceso restringido y pago sin duplicados | Plan, prototipo ejecutable, 114 pruebas, CI y documentación | [Desafio-B/README.md](Desafio-B/README.md) |

## Enfoque común

| Principio | En el Reto A | En el Reto B |
|---|---|---|
| La IA acelera; las pruebas garantizan | Agentes analizan el PL/SQL; las pruebas de equivalencia contra Oracle deciden | Un agente de código construye; las pruebas y las compuertas de calidad deciden |
| Reglas de negocio deterministas | Reglas migradas a Java y verificadas contra Oracle | Reglas del trámite en código y en la base de datos; el portal no usa IA |
| Especificar antes del código | Historias técnicas con Spec Kit, DoR, criterios y DoD | Spec Kit completo: constitución, spec, plan, tareas y análisis |
| Costo de IA medido y con tope | ≈ USD 685 con topes de USD 920 (LiteLLM y Langfuse) | Presupuesto ≈ USD 58,5 con tope de USD 90; **costo real USD 19** (una licencia Copilot Business, un mes) |
| Costo de operar IA | USD 0 | USD 0 |
| Datos hacia la IA | Código limpiado y datos sintéticos | Código y datos ficticios |
| Equipo | Líder técnico de IA, desarrollador senior, desarrollador junior, QA y negocio | El mismo equipo |

## Cómo se construyó el Reto B con IA

1. **Especificar antes del código** con [Spec Kit](https://github.github.com/spec-kit/):
   [constitución](.specify/memory/constitution.md) →
   [spec](specs/001-portal-tramites-mosquera/spec.md) → [plan](specs/001-portal-tramites-mosquera/plan.md)
   → [tareas con 7 historias técnicas](specs/001-portal-tramites-mosquera/tasks.md) →
   [análisis de consistencia](specs/001-portal-tramites-mosquera/checklists/analisis.md).
2. **Generar con un agente de código** guiado por [AGENTS.md](AGENTS.md); los comandos `/speckit-*`
   están en `.github/skills/`.
3. **Las pruebas deciden si el código entra**: 114 pruebas automatizadas, compuertas de formato y
   análisis estático, y CI en [.github/workflows/ci-desafio-b.yml](.github/workflows/ci-desafio-b.yml).
   Los errores reales de la IA que se atraparon están en la [bitácora](Desafio-B/docs/BITACORA_IA.md).
4. **Reglas del trámite en código determinista** y en la base de datos, nunca en la IA:
   [REGLAS.md](Desafio-B/docs/REGLAS.md).
5. **Costo de IA presupuestado y medido**: se construyó con una licencia Copilot Business de USD 19 al mes, separado del costo de operar.

## Ejecutar el Reto B

```bash
cd Desafio-B
docker compose up --build    # http://localhost:8080 · solo requiere Docker
```

Guía completa y guion de demostración: [Desafio-B/docs/OPERACION.md](Desafio-B/docs/OPERACION.md).

## Estructura del repositorio

```text
.
├── Desafio-A/                       plan de migración Oracle → PostgreSQL y diagramas
├── Desafio-B/                       portal de trámites: backend, frontend, Docker y docs
├── specs/001-portal-tramites-mosquera/   especificación Spec Kit del Reto B
├── .specify/                        constitución, plantillas y scripts de Spec Kit
├── .github/                         comandos de Spec Kit para el agente y CI
└── AGENTS.md                        instrucciones permanentes para el agente de código
```