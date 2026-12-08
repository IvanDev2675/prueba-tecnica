# Plan de implementación: Portal de trámites de Mosquera

**Rama**: `001-portal-tramites-mosquera` | **Fecha**: 2026-12-08 | **Spec**: [spec.md](spec.md)

**Entrada**: especificación de `specs/001-portal-tramites-mosquera/spec.md`.

## Resumen

Prototipo ejecutable de un portal municipal donde el ciudadano radica una solicitud de permiso de
modificación de su predio con anexos, obtiene un radicado y consulta el estado; un funcionario la
pasa a En revisión y la aprueba o rechaza; y una pasarela simulada confirma el pago con
idempotencia. Se construye como **un monolito modular** (Spring Boot + PostgreSQL) que además sirve
la interfaz React compilada. Las reglas del trámite viven en el backend con código determinista,
restricciones de PostgreSQL y pruebas automatizadas. El portal no usa IA; la IA solo se usa para
construirlo, con Spec Kit y un agente de código.

## Contexto técnico

**Lenguaje/Versión**: Java 17 (backend); TypeScript con React 19 (frontend).

**Dependencias principales**: Spring Boot 4.1.3 (Web MVC, Security, Data JPA, Validation, Flyway,
Actuator); driver PostgreSQL; React, React Router y Tailwind CSS, compilados con Vite.

**Almacenamiento**: PostgreSQL 17 para datos y actuaciones; sistema de archivos privado (volumen)
para anexos. En Azure: Azure Database for PostgreSQL y Azure Blob Storage.

**Pruebas**: JUnit 5, MockMvc y Testcontainers con PostgreSQL real (backend); Vitest y Testing
Library (frontend). `./mvnw verify` ejecuta todo.

**Plataforma objetivo**: contenedor Linux. Local con Docker Compose; diseño compatible con Azure
Container Apps.

**Tipo de proyecto**: aplicación web (backend + frontend en un solo artefacto desplegable).

**Metas de desempeño**: referencia de producción NFR-008 (p95 < 2 s); no se exige en el prototipo.

**Restricciones**: datos ficticios; integraciones simuladas; anexos de máximo 5 MB; sesión de 30
minutos; ejecución reproducible desde cero.

**Escala/Alcance**: demostración con 3 cuentas, 3 predios, 4 historias de usuario, unas 8 pantallas.

## Constitution Check

*Puerta previa a la investigación y revisada después del diseño.*

| Principio | Cómo lo cumple el plan | Estado |
|---|---|---|
| I. Especificación aprobada antes del código | spec, plan y tasks existen y se revisan antes de `/speckit-implement`; HT con DoR, criterios y DoD en `tasks.md` | Cumple |
| II. Reglas deterministas en el servidor | Reglas en servicios y dominio Java, reforzadas con restricciones, secuencia y trigger en PostgreSQL; identidad y rol tomados de la sesión; el portal no tiene funciones de IA | Cumple |
| III. Pruebas como puerta | Cada regla tiene pruebas del caso válido y rechazado (ver `contracts/api.md` y `tasks.md`); `./mvnw verify` en CI bloquea la integración | Cumple |
| IV. Solo datos ficticios hacia la IA | Datos de demostración con dominio reservado `.test`; sin datos personales reales | Cumple |
| V. Simplicidad | Un solo despliegue, paquetes por funcionalidad con controller, service, repository y DTO; una sola interfaz (`AlmacenamientoAnexos`) con una implementación hoy; desviación justificada en Complexity Tracking | Cumple con justificación |
| VI. Trazabilidad y costo de IA | Bitácora en `Desafio-B/docs/BITACORA_IA.md`; matriz requisito → HT → prueba en `Desafio-B/docs/REGLAS.md`; presupuesto abajo | Cumple |

Revisión posterior al diseño: sin cambios. No hay violaciones que justificar.

## Estructura del proyecto

### Documentación (esta funcionalidad)

```text
specs/001-portal-tramites-mosquera/
├── spec.md              especificación aprobada
├── plan.md              este plan
├── research.md          decisiones técnicas (ADR)
├── data-model.md        modelo de datos, estados y restricciones
├── quickstart.md        cómo levantar y validar los escenarios
├── contracts/api.md     contrato de la API REST y del webhook de pagos
├── checklists/          checklist de calidad de la spec
└── tasks.md             historias técnicas y tareas (/speckit-tasks)
```

### Código fuente

```text
Desafio-B/
├── backend/                         Spring Boot (Maven, Java 17)
│   ├── pom.xml                      compila también el frontend (frontend-maven-plugin)
│   └── src/
│       ├── main/java/com/sysman/tramites/
│       │   ├── comun/               errores RFC 9457, reloj, utilidades
│       │   ├── seguridad/           Spring Security, login por sesión, usuario actual
│       │   ├── usuario/             cuentas y roles
│       │   ├── predio/              predios y propietarios
│       │   ├── solicitud/           radicación, consulta, bandeja, estados y actuaciones
│       │   ├── anexo/               validación, detección de tipo y almacenamiento
│       │   ├── pago/                liquidación, webhook firmado y procesamiento idempotente
│       │   ├── simulador/           pasarela simulada (solo ambiente de demostración)
│       │   └── web/                 entrega de la SPA
│       ├── main/resources/
│       │   ├── db/migration/        scripts Flyway del esquema (V1, V2…)
│       │   └── db/demo/             datos de demostración (migración repetible)
│       └── test/java/…              pruebas unitarias (*Test) e integración (*IT)
├── frontend/                        React + TypeScript + Vite + Tailwind
│   └── src/ (api/, auth/, components/, pages/ciudadano, pages/funcionario, pages/pasarela)
├── Dockerfile                       construcción multi-etapa de la aplicación
├── docker-compose.yml               PostgreSQL + aplicación
└── docs/                            plan del reto, arquitectura, reglas, pruebas, operación, bitácora
```

**Decisión de estructura**: aplicación web con backend y frontend en carpetas separadas, pero un
solo artefacto desplegable: el build de Maven compila el frontend y lo empaqueta en el JAR.

## Diseño

### Componentes

| Componente | Responsabilidad |
|---|---|
| SPA React | Pantallas del ciudadano, del funcionario y de la pasarela simulada. Solo valida para mejorar la experiencia. |
| API REST (`/api`) | Autenticación por sesión, radicación multipart, consulta, bandeja, transiciones y webhook de pagos. |
| Dominio `solicitud` | Máquina de estados (`EstadoSolicitud`) y registro de actuaciones. |
| Dominio `pago` | Liquidación y procesamiento idempotente de confirmaciones. |
| `anexo` | Validación por contenido (firmas de archivo), huella SHA-256 y almacenamiento privado. |
| PostgreSQL | Fuente de verdad: restricciones únicas, `CHECK`, secuencia del radicado y trigger que impide modificar actuaciones. |
| Pasarela simulada | Componente separado lógicamente: firma la notificación con HMAC y la envía por HTTP al webhook, como lo haría una pasarela real. |

### Flujos críticos

1. **Radicación (FR-008 a FR-012)**: una sola transacción crea solicitud, anexos, actuación y
   liquidación. Los archivos se escriben dentro de la transacción y se borran si esta se revierte.
   La clave de idempotencia por ciudadano evita la doble radicación.
2. **Transición de estado (FR-018 a FR-022)**: el servicio carga la solicitud, verifica el estado
   esperado, aplica la transición del dominio y guarda con control de versión. Las transiciones no
   permitidas responden 409 sin cambios.
3. **Confirmación de pago (FR-026 a FR-029)**: el webhook verifica la firma HMAC, bloquea la
   liquidación por referencia (`SELECT … FOR UPDATE`), clasifica la confirmación (aplicada,
   duplicada, novedad o rechazo registrado), registra cada recepción y responde 200 con el
   resultado. La unicidad del identificador de transacción es la red de seguridad final.

Detalle: [data-model.md](data-model.md), [contracts/api.md](contracts/api.md),
[research.md](research.md).

### Seguridad

- Sesión HTTP con cookie `HttpOnly` y `SameSite=Lax`; expira a los 30 minutos; el ID de sesión se
  regenera al iniciar sesión.
- CSRF activo para la SPA (cookie `XSRF-TOKEN` + encabezado `X-XSRF-TOKEN`); el webhook queda
  exento porque se autentica con firma HMAC.
- Autorización por rol en Spring Security (`/api/bandeja/**` solo funcionario; radicación y
  consulta propia solo ciudadano) y por propietario en las consultas (`radicado + ciudadano`); un
  recurso ajeno responde 404.
- Contraseñas con BCrypt. Secretos (base de datos, secreto de la pasarela) por variables de entorno.

## Estrategia de pruebas

| Nivel | Herramienta | Qué cubre |
|---|---|---|
| Unitarias de dominio | JUnit 5 | Máquina de estados, detección de tipo de archivo, validación de anexos, firma HMAC, formato del radicado |
| Integración y recorridos | Spring Boot Test + MockMvc + Testcontainers (PostgreSQL 17) | Radicación, acceso restringido, transiciones, idempotencia de radicación y pago (incluida concurrencia), inmutabilidad de actuaciones |
| Frontend | Vitest + Testing Library | Validaciones del formulario, cliente HTTP con CSRF, componentes de estado |
| Recorrido manual | Guía en `quickstart.md` | Demostración de 20 minutos |

`./mvnw test` ejecuta pruebas unitarias sin Docker; `./mvnw verify` ejecuta todo, incluidas las de
integración y las del frontend. CI (GitHub Actions) ejecuta `./mvnw verify` en cada push.

## Costo de construir con IA

Tarifas verificadas en la documentación oficial de GitHub Copilot (por millón de tokens; 1 AI
credit = USD 0,01), iguales a las tarifas de Anthropic usadas en el Desafío A:

| Modelo | Entrada | Entrada en caché | Salida |
|---|---|---|---|
| Claude Sonnet 5.5 (estándar) | USD 2 | USD 0,10 | USD 10 |
| Claude Opus 5.5 (alto) | USD 4 | USD 0,20 | USD 20 |

| Concepto | Supuesto | Modelo | USD |
|---|---|---|---|
| Especificación, plan y tareas | 3 M tokens de entrada + 0,3 M de salida | Sonnet 5.5 | 9,0 |
| Implementación de 7 HT | Por HT: 1,5 M de entrada + 60.000 de salida (mismo supuesto del Desafío A) | Sonnet 5.5 | 25,2 |
| Revisiones críticas (seguridad, idempotencia) | 2 × (0,5 M de entrada + 20.000 de salida) | Opus 5.5 | 4,8 |
| Contingencia 50 % | Reintentos y retrabajo | - | 19,5 |
| **Presupuesto** | | | **≈ 58,5 · tope duro 90** |

- Escenario conservador sin caché; con caché de prompts el costo real debe ser menor.
- 58,5 USD ≈ 5.850 AI credits. Con 4 licencias Copilot Business (líder, senior, junior y QA: USD 76
  al mes, 7.600 créditos compartidos) el consumo cabe en el fondo incluido; el costo incremental
  esperado es USD 0 sobre las licencias.
- Medición: reporte de uso de Copilot por usuario, modelo y día; cada sesión se registra por HT en
  la bitácora. **Costo real: USD 19**, una licencia Copilot Business durante un mes. Topes: presupuestos por usuario con corte duro (líder 30, senior 30, junior 20, QA
  10 = USD 90) y alertas de la organización al 50 %, 80 % y 100 %.
- Ante sobreconsumo: revisar las sesiones más costosas, reducir contexto (spec y tareas en lugar
  del repositorio completo), usar el modelo estándar para tareas simples y ampliar el tope solo con
  aprobación del líder técnico.
- **Costo de operar IA en el portal: USD 0**, porque no tiene funciones de IA.

## Complexity Tracking

| Violación | Por qué se necesita | Alternativa más simple descartada |
|---|---|---|
| Interfaz `AlmacenamientoAnexos` con una sola implementación (local); el principio V pide más de una o un simulador | Producción guarda los anexos en Azure Blob Storage (D14). La interfaz permite cambiar el almacenamiento por configuración y sustituirlo en la prueba de atomicidad (`RadicacionAtomicaIT`) | Clase concreta: obligaría a tocar los servicios al pasar a Azure y no permitiría simular el fallo del disco |
| Plugin de build `spring-javaformat` (sin dependencias en tiempo de ejecución) | La constitución exige una compuerta de formato | Revisión manual del formato: no es repetible ni bloquea el build |