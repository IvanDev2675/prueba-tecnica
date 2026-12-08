# Bitácora de construcción con IA - Desafío B

Evidencia de cómo se usó la IA para construir el prototipo, cuánto costó y cómo se verificó su
trabajo (principio VI de la [constitución](../../.specify/memory/constitution.md)).

## Cómo se mide el costo

| Concepto | Valor | Fuente |
|---|---|---|
| Herramienta | GitHub Copilot, agente en VS Code, con Spec Kit 1.4.9 | - |
| Licencia usada | **Una licencia Copilot Business: USD 19 por usuario al mes.** Incluye 1.900 AI credits por usuario cada mes, compartidos en la organización; el saldo se renueva cada mes | [Planes de Copilot](https://docs.github.com/copilot/get-started/plans) |
| Tarifas por token | Claude Sonnet 5.5: USD 2 de entrada / 10 de salida por millón; Claude Opus 5.5: USD 4 / 20 | [Modelos y precios de Copilot](https://docs.github.com/en/copilot/reference/copilot-billing/models-and-pricing) |
| Equivalencia | 1 AI credit = USD 0,01; el uso que supera el fondo compartido se factura aparte | [Facturación por uso](https://docs.github.com/en/copilot/concepts/billing-and-usage/organizations-and-enterprises/billing) |
| Presupuesto por consumo | ≈ USD 58,5 (≈ 5.850 créditos), tope duro USD 90, para el equipo de 4 licencias | [plan.md](../../specs/001-portal-tramites-mosquera/plan.md) |
| Costo real de construir | **USD 19: una licencia Copilot Business durante un mes** | Factura mensual de la licencia |
| Costo de operar IA en el portal | USD 0: el portal no usa IA | Constitución, principio II |

## Resultado frente al presupuesto

| Concepto | USD |
|---|---|
| Presupuesto por consumo (spec, plan, 7 HT, revisiones y 50 % de contingencia) | ≈ 58,5 |
| Tope duro | 90 |
| **Costo real: 1 licencia Copilot Business × 1 mes** | **19** |

**Lectura:** con una licencia por usuario, el costo de construir con IA es **fijo y mensual**: el
prototipo completo (spec, plan, 7 historias técnicas, 114 pruebas y documentación) se construyó con
una licencia de USD 19. El presupuesto por tokens sirve de referencia para comparar con un modelo de
pago por uso por API y para fijar topes si el consumo supera lo incluido en la licencia.

**Limitaciones de la medición** (se reconocen, no se estiman):

- El reporte de GitHub muestra el consumo por modelo y por día, no por historia técnica; la
  distribución por sesión no se puede reconstruir después.
- **Mejora para el equipo:** separar el consumo por HT desde el inicio, con presupuesto por usuario y
  centro de costo por proyecto en Copilot Business, y registrar el consumo acumulado al cerrar cada
  HT. Así se sabe si una HT se acerca al fondo mensual antes de que haya cobros adicionales.

## Registro de sesiones

| Fecha | Herramienta y modelo | Fase o HT | Qué hizo la IA | Revisión humana | Consumo |
|---|---|---|---|---|---|
| 2026-12-08 | Copilot en VS Code; GPT-6 Luna, GPT-6.1 Sol y Claude Opus 5.5 | Especificación | Analizó el enunciado y la rúbrica; propuso alcance y stack; inicializó Spec Kit; redactó la constitución, `spec.md` y su checklist | El líder respondió como negocio 3 aclaraciones; revisó la spec contra el enunciado y corrigió la regla del pago | Incluido en el total |
| 2026-12-08 | Copilot en VS Code; Claude Opus 5.5 | Plan y tareas | `plan.md`, `research.md`, `data-model.md`, `contracts/api.md` y `tasks.md` con 7 HT | Líder técnico | Incluido en el total |
| 2026-12-08 | Copilot en VS Code; Claude Opus 5.5 | HT-01 a HT-05 (backend) | Esqueleto con Spring Initializr, migraciones, dominio, servicios, seguridad, pagos y 73 pruebas | Líder técnico; las pruebas atraparon 2 errores (tabla siguiente) | Incluido en el total |
| 2026-12-08 | Subagente de Copilot, en paralelo y guiado por el contrato de API | HT-01 a HT-05 (frontend) | SPA React con TypeScript, pantallas de ciudadano, funcionario y pasarela simulada, y pruebas Vitest | Líder técnico: revisión contra el contrato y prueba manual del recorrido | Incluido en el total |
| 2026-12-08 | Copilot en VS Code; Claude Opus 5.5 | HT-06 y HT-07 | Docker, Compose, CI, plan del reto, diagramas, reglas, pruebas y guía de operación | Líder técnico | Incluido en el total |
| 2026-12-08 | Copilot en VS Code; Claude Opus 5.5 | Convergencia (T041 a T045) | `/speckit-analyze` de spec, plan y tareas contra la constitución; correcciones: compuertas de calidad, prueba de atomicidad e imágenes fijadas | Líder técnico aprobó las correcciones; [informe](../../specs/001-portal-tramites-mosquera/checklists/analisis.md) | Incluido en el total |

## Errores de la IA detectados por pruebas

Fallos **reales** del código generado, no simulados:

| Fecha | HT | Prueba que lo detectó | Qué hizo mal el código generado | Corrección | Real o simulación |
|---|---|---|---|---|---|
| 2026-12-08 | HT-05 | Todas las `*IT`: la aplicación no arrancaba. Las 30 unitarias estaban en verde. | `FirmaPasarela` se generó con dos constructores (uno para Spring y otro para pruebas unitarias); Spring no supo cuál usar (`NoSuchMethodException <init>()`). | `@Autowired` en el constructor que recibe `PortalProperties`. | Real |
| 2026-12-08 | HT-04 | 7 pruebas de `RevisionSolicitudIT` y `ConfirmacionPagoIT.elPagoDeUnaSolicitudRechazadaQuedaComoNovedad` (HTTP 500). | `RevisionService` llamaba `saveAndFlush()` sobre una solicitud ya cargada: Spring Data hizo *merge* y Hibernate copió vacía la nueva actuación `@Immutable`. PostgreSQL rechazó el `INSERT` por `NOT NULL`. | Usar `flush()`, que persiste la actuación y valida la versión. | Real |
| 2026-12-08 | HT-02 | `formato.test.ts` al ejecutar `./mvnw verify` con el Node fijado (v22.23.5). | El formato de pesos dependía de los datos de idioma de Node: con Node 22.18 mostraba `$ 125.000,00` y con el Node del build `$ 125.000`. Pasaba en la máquina del agente. | Fijar los decimales del formato (0, habitual en COP). | Real |
| 2026-12-08 | HT-01 | Revisión manual en el navegador (página en blanco); después, la prueba de regresión `EntregaSpaIT`. | Las rutas de la SPA solo revisaban el primer segmento: `/assets/*.js` y `*.css` se respondían con `index.html`. Ninguna prueba cargaba la interfaz. | `SpaConfig`: sirve el archivo si existe, `index.html` solo para rutas sin extensión y 404 en otro caso. | Real |

**Lección:** las dos primeras fallas pasaban las pruebas unitarias; las atraparon las pruebas de
integración contra PostgreSQL real. La tercera la atrapó el build con versiones fijadas. La cuarta,
la revisión humana, que además dejó una prueba nueva. Ninguna capa sola habría bastado.

## Otros hallazgos durante la construcción

No son reglas del trámite, pero muestran cómo se verificó el trabajo:

- **Compuerta de calidad omitida (detectada por `/speckit-analyze`)**: la constitución exige formato y
  análisis estático, pero el agente no los conectó al build. Al activarlos, detectaron 40 archivos
  Java con formato distinto al estándar y un *cast* redundante. Las pruebas no podían detectarlo
  porque no fallan cuando una compuerta falta. Ver el [informe del análisis](../../specs/001-portal-tramites-mosquera/checklists/analisis.md).
- **Configuración del build**: la ejecución `npm-test` ignoraba `-DskipFrontend`; lo detectó el
  propio build y se corrigió con la propiedad `skipFrontendTests`.
- **CSRF**: con la configuración abreviada `csrf.spa()` no se emitía la cookie `XSRF-TOKEN` que lee
  la SPA. Se cambió por una configuración explícita y se verificó con una prueba sobre HTTP real
  (`RecorridoHttpIT`), porque el entorno simulado de MockMvc no mostraba la cookie.
- **Una prueba demasiado estricta**: comparaba el cuerpo completo del 404, que incluye la ruta pedida.
  Se ajustó para comparar estado, título y detalle, sin relajar la regla de no exponer datos.

## Datos enviados a la IA

Solo el enunciado del reto, documentos de referencia sin datos personales, el código del repositorio y datos
ficticios. Ningún dato personal real, anexo real, credencial ni secreto.