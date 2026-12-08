# Pruebas del portal

Las pruebas salen de los criterios de aceptación de cada historia técnica
([tasks.md](../../specs/001-portal-tramites-mosquera/tasks.md)) y son la condición para integrar el
código generado con IA (constitución, principio III).

## Cómo ejecutarlas

| Comando (desde `Desafio-B/backend`) | Qué ejecuta | Requiere |
|---|---|---|
| `./mvnw verify` | **Todo**: compila y prueba el frontend, ejecuta las pruebas unitarias y las de integración, y empaqueta | Java 17 y Docker en ejecución |
| `./mvnw test -DskipFrontend=true` | Solo las pruebas unitarias del backend (segundos, sin Docker) | Java 17 |
| `./mvnw verify -DskipFrontend=true` | Backend completo sin el frontend | Java 17 y Docker |
| `./mvnw verify -DskipFrontend=true -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false -Dit.test=ConfirmacionPagoIT` | Una sola clase de integración | Java 17 y Docker |
| `npm test` (desde `Desafio-B/frontend`) | Solo el frontend | Node 22 |

En Windows: `mvnw.cmd`. Maven descarga su propio Node (v22.23.5) para que el resultado no dependa del
Node instalado en la máquina.

**Último resultado** (2026-12-08, `./mvnw verify`): **114 pruebas en verde** y compuertas de calidad aprobadas, en unos 2 minutos.

| Nivel | Pruebas | Herramienta |
|---|---|---|
| Frontend | 36 en 7 archivos | Vitest + Testing Library + jsdom |
| Unitarias del backend | 30 en 5 clases | JUnit 5 + AssertJ (sin base de datos) |
| Integración del backend | 48 en 9 clases | Spring Boot Test + MockMvc + Testcontainers (PostgreSQL 17) |

CI: [.github/workflows/ci-desafio-b.yml](../../.github/workflows/ci-desafio-b.yml) ejecuta
`./mvnw verify` en cada push y publica los reportes si algo falla.

## Compuertas de calidad

`./mvnw verify` también aplica las compuertas que exige la constitución. Si alguna falla, el build
falla:

| Compuerta | Herramienta | Corrección local |
|---|---|---|
| Formato del código Java | `spring-javaformat` (fase `validate`) | `./mvnw spring-javaformat:apply` |
| Análisis estático de Java | Compilador con `-Xlint:all`; las advertencias son errores | Corregir la advertencia indicada |
| Análisis estático del frontend | `oxlint` (`npm run lint`) | Corregir el hallazgo indicado |
| Tipos del frontend | `tsc -b` en modo estricto | Corregir el tipo indicado |

Instalación de dependencias del frontend: en local se usa `npm install` (respeta el
`package-lock.json` y evita bloqueos de archivos en Windows). En CI y Docker se usa `npm ci` con
`-DnpmInstalar=ci`.

**Accesibilidad:** las pruebas del frontend buscan los campos por su etiqueta (`getByLabelText`) y
por su rol, lo que verifica que cada control tenga una etiqueta asociada. La navegación con teclado y
el ancho de 360 px se revisaron manualmente; una auditoría automatizada (por ejemplo, axe) queda
pendiente para antes de producción.

## Inventario

### Unitarias del backend (`*Test`, Surefire)

| Clase | Pruebas | Qué verifica | HT |
|---|---|---|---|
| `SolicitudTransicionesTest` | 9 | Tabla completa de transiciones, fecha de revisión solo con la decisión, motivo de rechazo, estados finales y pago sin cambio de estado | HT-04 |
| `ValidadorAnexosTest` | 10 | Anexo obligatorio, máximo 5, tipo por contenido, archivo vacío, límite de 5 MB exacto, saneamiento del nombre | HT-02 |
| `DetectorTipoArchivoTest` | 5 | Firmas de PDF, PNG y JPEG; rechazo de ejecutables y contenido corto | HT-02 |
| `FirmaPasarelaTest` | 4 | HMAC válido, cuerpo alterado, otro secreto y encabezados mal formados | HT-05 |
| `GeneradorRadicadoTest` | 2 | Formato `MOS-AAAA-NNNNNN` y referencia de pago | HT-02 |

### Integración (`*IT`, Failsafe, PostgreSQL real)

| Clase | Pruebas | Qué verifica | HT |
|---|---|---|---|
| `RadicacionIT` | 9 | Radicación completa, predio seleccionado o escrito, rechazos sin crear filas ni consumir radicado, predio ajeno con el mismo mensaje, idempotencia (también simultánea) y 10 radicaciones simultáneas con radicados distintos | HT-02 |
| `ConsultaSolicitudIT` | 5 | Solo solicitudes propias y en orden; detalle completo; solicitud ajena igual que inexistente; anexo solo para el titular; búsqueda por radicado | HT-03 |
| `RevisionSolicitudIT` | 8 | Recorrido hasta Aprobada, rechazo con motivo visible, 400 sin motivo, 409 en transiciones no permitidas, estado cambiado, dos funcionarios a la vez, filtro de bandeja y actuaciones inmutables en la base | HT-04 |
| `RadicacionAtomicaIT` | 1 | Si falla el guardado de un anexo a mitad de la radicación, no queda solicitud, liquidación ni archivo; el reintento funciona | HT-02 |
| `ConfirmacionPagoIT` | 11 | Pago aplicado, duplicado, **10 confirmaciones simultáneas → 1 pago**, firma inválida, las 5 novedades, pago rechazado y reintento, cuerpo mal formado | HT-05 |
| `SeguridadIT` | 7 | 401 sin sesión, credenciales inválidas, rol en la sesión, ciudadano sin bandeja, funcionario sin radicar, CSRF obligatorio, salud pública | HT-01 |
| `RecorridoHttpIT` | 3 | Sobre **HTTP real**: cookie CSRF legible por la SPA, login sin token rechazado y recorrido radicar → pagar → reenviar la confirmación sin duplicar | HT-01, HT-05 |
| `EntregaSpaIT` | 4 | Archivos estáticos con su tipo, rutas del navegador hacia `index.html` y 404 para archivos inexistentes (regresión) | HT-01 |

### Frontend (Vitest)

| Archivo | Qué verifica |
|---|---|
| `api/cliente.test.ts` | El POST lleva `X-XSRF-TOKEN` con el valor de la cookie y el GET no; los errores `problem+json` se convierten en errores tipados con campos |
| `pages/ciudadano/NuevaSolicitud.test.tsx` | Sin anexos muestra "Debe adjuntar al menos un soporte." y no llama a la API; validaciones del formulario |
| `pages/funcionario/PanelAcciones.test.tsx` | Rechazar sin motivo no llama a la API; con motivo envía la acción y el estado esperado; acciones según el estado |
| `auth/RutaProtegida.test.tsx` | Sin sesión redirige a ingresar; un rol equivocado ve "No tiene permiso" |
| `pages/Ingresar.test.tsx` | Error genérico ante credenciales inválidas |
| `formato.test.ts` | Fechas en hora de Colombia y pesos colombianos |
| `components/EstadoBadge.test.tsx` | Etiquetas de estado en español |

## Cómo se prueba la concurrencia

`PruebaIntegracion.enParalelo` lanza las peticiones en hilos que esperan una misma señal de salida y
las libera a la vez. Así se comprueban las garantías que solo la base de datos puede dar: radicados
únicos, una sola solicitud por clave de idempotencia, un solo cambio de estado y una sola
confirmación aplicada.

## Datos de prueba

Las pruebas usan las cuentas y predios ficticios de `db/demo/R__datos_demo.sql`. Cada prueba radica
sus propias solicitudes, de modo que no depende del orden ni de otras pruebas. Los anexos de prueba
se guardan en `target/`.

## Revisión manual

Antes de entregar se recorrió la demo en el navegador sobre `docker compose up --build`. Las capturas
están en [evidencias/](evidencias/):

| Captura | Qué muestra |
|---|---|
| [01-radicacion-exitosa.png](evidencias/01-radicacion-exitosa.png) | Radicado generado, estado, anexo, historial y liquidación |
| [02-pasarela-confirmacion-duplicada.png](evidencias/02-pasarela-confirmacion-duplicada.png) | Pago aplicado y reenvío con `duplicada: sí` |
| [03-acceso-restringido.png](evidencias/03-acceso-restringido.png) | Bruno no puede ver la solicitud de Ana |
| [04-bandeja-funcionaria.png](evidencias/04-bandeja-funcionaria.png) | Bandeja con estado y pago |
| [05-aprobada-con-fecha-de-revision.png](evidencias/05-aprobada-con-fecha-de-revision.png) | Aprobada, fecha de revisión, historial y pago verificado |

Esta revisión encontró un error que ninguna prueba cubría (los archivos de la SPA se respondían como
`index.html`). Se corrigió y se agregó la prueba de regresión `EntregaSpaIT`. Detalle en la
[bitácora de IA](BITACORA_IA.md).
