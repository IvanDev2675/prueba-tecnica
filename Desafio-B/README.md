# Desafío B — Portal municipal de trámites y pagos (Mosquera)

Prototipo ejecutable con datos ficticios: el ciudadano radica una solicitud de permiso para
modificar su predio, obtiene un radicado y consulta el estado; un funcionario la revisa y la aprueba
o rechaza; y una pasarela simulada confirma el pago sin duplicarlo. **El portal no usa IA:** la IA
se usó para construirlo, con Spec Kit, un agente de código y pruebas como condición para integrar.

**Empiece por el plan:** [docs/PLAN_DESAFIO_B.md](docs/PLAN_DESAFIO_B.md).

## El reto

Una alcaldía (se supone la de Mosquera) quiere un portal donde el ciudadano radique una solicitud de
permiso para modificar su predio y la deje en estado Radicada; luego un funcionario la revisa y la
aprueba, actualizando la fecha de revisión. Se pide:

1. **Alcance inicial**: qué necesita el ciudadano en cada recorrido, qué ve el funcionario y qué
   información se intercambia con la alcaldía.
2. **Arquitectura e integraciones**: portal, backend, anexos, registro de actuaciones, integración
   con el expediente, y registro y conciliación de la confirmación del pago.
3. **Papel de la IA**: dónde acelera la construcción, qué validaciones quedan como reglas
   verificables y quién aprueba los cambios a los requisitos del trámite.
4. **Aplicación funcionando**: el ciudadano se identifica, selecciona o indica su predio, diligencia
   el formulario, adjunta al menos un soporte y envía; obtiene un radicado y consulta el estado; un
   funcionario ve la solicitud y la pasa a En revisión. Deben poder verificarse el **acceso
   restringido** y la **confirmación de pago duplicada**.

Además: qué se entrega primero, cómo se organiza el equipo, qué evidencias se exigen antes de
producción, herramientas, calidad y documentación.

## Levantar y probar

```bash
docker compose up --build            # demo en http://localhost:8080 (solo requiere Docker)

cd backend
./mvnw verify                        # 114 pruebas + formato y análisis estático (Java 17 + Docker)
```

Cuentas de demostración (contraseña `Demo2026*`):

| Cuenta | Rol |
|---|---|
| `ana.demo@demo.mosquera.test` | Ciudadana con 2 predios |
| `bruno.demo@demo.mosquera.test` | Ciudadano con 1 predio |
| `laura.funcionaria@demo.mosquera.test` | Funcionaria |

Guion de 20 minutos, configuración y solución de problemas: [docs/OPERACION.md](docs/OPERACION.md).

## Lo que pide el reto y dónde está

| Pedido | Dónde |
|---|---|
| Bloque 1: qué se entrega primero, equipo y evidencias para producción | [PLAN · secciones 0, 1, 2 y 9](docs/PLAN_DESAFIO_B.md) |
| Supuestos y contradicciones del reto | [PLAN · sección 0](docs/PLAN_DESAFIO_B.md) y [spec.md](../specs/001-portal-tramites-mosquera/spec.md) |
| 1. Alcance inicial: ciudadano, funcionario e información intercambiada | [PLAN · sección 3](docs/PLAN_DESAFIO_B.md) |
| 2. Arquitectura, anexos, actuaciones, expediente y conciliación del pago | [PLAN · sección 4](docs/PLAN_DESAFIO_B.md) y [diagramas/](docs/diagramas/) |
| 3. Papel de la IA, reglas verificables y aprobación de cambios | [PLAN · sección 5](docs/PLAN_DESAFIO_B.md) y [REGLAS.md](docs/REGLAS.md) |
| Herramientas y datos que van o no a la IA | [PLAN · sección 6](docs/PLAN_DESAFIO_B.md) |
| Costos de IA: supuestos, medición, alertas y respuesta | [PLAN · sección 7](docs/PLAN_DESAFIO_B.md) y [BITACORA_IA.md](docs/BITACORA_IA.md) |
| Aplicación funcionando (radicación, radicado, estados, acceso restringido, pago duplicado) | Este proyecto; [evidencias/](docs/evidencias/) |
| Calidad: criterios medibles, pruebas automatizadas y revisión humana | [PLAN · sección 8](docs/PLAN_DESAFIO_B.md) y [PRUEBAS.md](docs/PRUEBAS.md) |
| Documentación: arquitectura, decisiones, reglas, interfaces, pruebas y operación | Tabla siguiente |

| Documento | Ubicación |
|---|---|
| Arquitectura | [PLAN · sección 4](docs/PLAN_DESAFIO_B.md), [diagramas/](docs/diagramas/) |
| Decisiones técnicas (ADR) | [research.md](../specs/001-portal-tramites-mosquera/research.md) |
| Reglas de negocio | [REGLAS.md](docs/REGLAS.md) |
| Interfaces | [contracts/api.md](../specs/001-portal-tramites-mosquera/contracts/api.md), [data-model.md](../specs/001-portal-tramites-mosquera/data-model.md) |
| Pruebas | [PRUEBAS.md](docs/PRUEBAS.md) |
| Guía de operación | [OPERACION.md](docs/OPERACION.md) |
| Especificación e historias técnicas | [spec.md](../specs/001-portal-tramites-mosquera/spec.md), [tasks.md](../specs/001-portal-tramites-mosquera/tasks.md) |
| Uso de IA, costos y errores atrapados | [BITACORA_IA.md](docs/BITACORA_IA.md) |

## Decisiones clave

| Tema | Decisión |
|---|---|
| Primer entregable | Especificación aprobada y recorrido vertical radicar → consultar con acceso restringido |
| Estados | Radicada → En revisión → Aprobada o Rechazada con motivo; la fecha de revisión se registra con la decisión |
| Pago | Liquidación con confirmación idempotente por webhook firmado; se muestra verificado pero no condiciona la aprobación |
| Arquitectura | Monolito modular: una imagen sirve la SPA React y la API Spring Boot sobre PostgreSQL |
| Reglas del trámite | En código determinista y en restricciones de la base; el portal no usa IA |
| IA | Spec Kit, `AGENTS.md` y agente de código; las pruebas y las compuertas de calidad deciden qué entra |
| Costo de construir con IA | **USD 19**: una licencia Copilot Business durante un mes; presupuesto de referencia ≈ USD 58,5 con tope de USD 90; operar cuesta USD 0 en IA |

## Stack

Java 17 · Spring Boot 4.1.3 · PostgreSQL 17 · Flyway · React 19 · TypeScript · Tailwind CSS ·
Vite · JUnit 5 · Testcontainers · Vitest · Docker Compose · GitHub Actions. Monolito modular: una
sola imagen sirve la SPA y la API.

```text
Desafio-B/
  backend/              Spring Boot: código por funcionalidad, scripts SQL (Flyway) y pruebas
  frontend/             React + TypeScript y sus pruebas
  docs/                 plan, reglas, pruebas, operación, bitácora de IA, diagramas y evidencias
  Dockerfile            imagen única (SPA + API) con usuario sin privilegios
  docker-compose.yml    PostgreSQL 17 + portal
```