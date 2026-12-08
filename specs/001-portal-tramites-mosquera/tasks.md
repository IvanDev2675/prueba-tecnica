---
description: "Historias técnicas y tareas del portal de trámites de Mosquera"
---

# Tareas: Portal de trámites de Mosquera

**Entrada**: `specs/001-portal-tramites-mosquera/` (spec, plan, research, data-model, contracts)

**Pruebas**: obligatorias por la constitución (principio III). Cada historia escribe primero las
pruebas derivadas de sus criterios de aceptación.

**Organización**: una historia técnica (HT) por fase. Rutas relativas a `Desafio-B/`.

## Formato: `[ID] [P?] [Historia] Descripción`

- **[P]**: puede ejecutarse en paralelo (archivos distintos, sin dependencias pendientes).
- **[USn]**: historia de usuario de la spec a la que pertenece la tarea.

## Definiciones comunes

**DoR común** (toda HT): criterios de aceptación en la spec aprobados por negocio; contrato de API
y modelo de datos definidos; dependencias previas terminadas; datos de prueba ficticios disponibles.

**DoD común** (toda HT): pruebas de los criterios escritas y en verde con `./mvnw verify`; pull
request revisado por una persona (el senior revisa al junior; el líder revisa al senior, seguridad y
migraciones); sin datos personales reales ni secretos; documentación afectada actualizada; sesión de
IA registrada en `docs/BITACORA_IA.md` con su consumo y, si una prueba atrapó un error del código
generado, el caso documentado.

---

## Fase 1: Preparación (HT-01, parte 1)

- [X] T001 Crear el backend con Spring Initializr (Boot 4.1.3, Java 17) en `backend/` con Maven Wrapper
- [X] T002 [P] Crear el frontend con la plantilla React + TypeScript de Vite en `frontend/` y agregar Tailwind CSS y React Router
- [X] T003 [P] Configurar `frontend/vite.config.ts` con proxy `/api` hacia `localhost:8080` y Vitest con jsdom
- [X] T004 Integrar el build del frontend en `backend/pom.xml` (frontend-maven-plugin + copia de `frontend/dist` a `static/`) y separar unitarias (Surefire) de integración (Failsafe)

---

## Fase 2: Fundaciones (HT-01, parte 2)

### HT-01 · Habilitando la base del portal

- **Descripción**: esquema de base de datos, datos de demostración, seguridad por sesión y roles,
  formato de errores y entrega de la SPA, para que las historias de usuario se construyan encima.
- **DoR**: DoR común; decisiones D3, D4, D11 y D12 aprobadas.
- **Criterios de aceptación**:
  1. La aplicación arranca contra una base vacía y Flyway crea el esquema y los datos de demo sin
     pasos manuales.
  2. Una petición a `/api/**` sin sesión responde 401; un ciudadano en `/api/bandeja` responde 403.
  3. Login con credenciales inválidas responde 401 con un mensaje genérico; con válidas devuelve el
     rol y crea la sesión.
  4. Un `UPDATE` o `DELETE` sobre `actuacion` falla en la base.
- **DoD**: DoD común.

- [X] T005 Crear `backend/src/main/resources/db/migration/V1__esquema_inicial.sql` con tablas, restricciones, secuencia, catálogo y trigger de inmutabilidad según `data-model.md`
- [X] T006 [P] Crear `backend/src/main/resources/db/demo/R__datos_demo.sql` con 2 ciudadanos, 1 funcionaria y 3 predios ficticios (contraseñas BCrypt)
- [X] T007 [P] Configurar `backend/src/main/resources/application.properties` (sesión 30 min, multipart, Flyway, zona horaria, valor de liquidación, pasarela simulada) por variables de entorno
- [X] T008 Implementar seguridad en `backend/src/main/java/com/sysman/tramites/seguridad/` (SecurityConfig, AuthController, UsuarioActual, carga de usuarios)
- [X] T009 [P] Implementar errores RFC 9457 en `backend/src/main/java/com/sysman/tramites/comun/ManejadorErrores.java`
- [X] T010 [P] Implementar `backend/src/main/java/com/sysman/tramites/web/SpaConfig.java` para servir la SPA (archivos estáticos y rutas del navegador)
- [X] T011 Escribir `backend/src/test/java/com/sysman/tramites/SeguridadIT.java` (401, 403, login válido e inválido) y `ActuacionInmutableIT` dentro de las pruebas de revisión
- [X] T012 [P] Implementar en el frontend el cliente HTTP con CSRF (`frontend/src/api/cliente.ts`), tipos del contrato, contexto de sesión, login, rutas protegidas por rol y la estructura visual con aviso de datos ficticios

**Punto de control**: login funcionando por rol y base reproducible.

---

## Fase 3: Historia de usuario 1 - Radicar una solicitud sobre un predio propio (P1) MVP

### HT-02 · Radicando una solicitud con anexos

- **Descripción**: el ciudadano radica sobre su predio con formulario y de 1 a 5 anexos; obtiene
  un radicado único en estado Radicada con su actuación y su liquidación.
- **DoR**: DoR común; HT-01 terminada; catálogo de tipos y límites de anexos aprobados.
- **Criterios de aceptación** (escenarios 1 a 9 de la HU1):
  1. Radicación válida → 201, radicado `MOS-AAAA-NNNNNN`, estado RADICADA, 1 actuación RADICACION y
     1 liquidación PENDIENTE.
  2. Sin anexos, tipo no permitido, contenido que no corresponde, archivo vacío o mayor de 5 MB,
     más de 5 anexos o sin autorización de datos → 400 y 0 filas nuevas.
  3. Predio ajeno o inexistente → 400 con el mismo mensaje.
  4. Reenvío con la misma clave de idempotencia → mismo radicado y 1 sola solicitud.
  5. 10 radicaciones simultáneas → 10 radicados distintos.
  6. Funcionario que intenta radicar → 403.
- **DoD**: DoD común; prueba de interfaz que demuestra la validación de anexos en el formulario.

- [X] T013 [P] [US1] Escribir pruebas unitarias `DetectorTipoArchivoTest` y `ValidadorAnexosTest` en `backend/src/test/java/com/sysman/tramites/anexo/`
- [X] T014 [P] [US1] Escribir `backend/src/test/java/com/sysman/tramites/solicitud/RadicacionIT.java` con los criterios 1 a 6
- [X] T015 [P] [US1] Implementar entidades y repositorios de usuario, predio y catálogo en `usuario/`, `predio/` y `solicitud/`
- [X] T016 [P] [US1] Implementar `anexo/DetectorTipoArchivo.java`, `anexo/ValidadorAnexos.java`, `anexo/AlmacenamientoAnexos.java` y `anexo/AlmacenamientoLocal.java`
- [X] T017 [US1] Implementar `solicitud/RadicacionService.java` (transacción completa, idempotencia, limpieza de archivos al revertir) y `solicitud/GeneradorRadicado.java`
- [X] T018 [US1] Implementar `solicitud/SolicitudController.java` (`POST /api/solicitudes`), `predio/PredioController.java` y `solicitud/TipoModificacionController.java`
- [X] T019 [US1] Implementar en el frontend la pantalla Nueva solicitud (`frontend/src/pages/ciudadano/`) con validaciones, clave de idempotencia y errores por campo, con su prueba en Vitest

**Punto de control**: la HU1 funciona y se prueba sola.

---

## Fase 4: Historia de usuario 2 - Consultar estado e historial (P2)

### HT-03 · Consultando mis solicitudes con acceso restringido

- **Descripción**: el ciudadano ve la lista y el detalle de sus solicitudes, con anexos, historial
  y pago; nunca ve las de otro ciudadano.
- **DoR**: DoR común; HT-02 terminada.
- **Criterios de aceptación** (escenarios 1 a 4 de la HU2):
  1. La lista solo contiene solicitudes propias, de la más reciente a la más antigua.
  2. El detalle propio incluye anexos, actuaciones, liquidación y fecha de revisión.
  3. Detalle o anexo de otro ciudadano → 404, igual que un radicado inexistente.
  4. Para el ciudadano, `actorNombre` y `solicitante` vienen vacíos.
- **DoD**: DoD común.

- [X] T020 [P] [US2] Escribir `backend/src/test/java/com/sysman/tramites/solicitud/ConsultaSolicitudIT.java`
- [X] T021 [US2] Implementar `solicitud/ConsultaSolicitudService.java` y los DTO de lista y detalle
- [X] T022 [US2] Exponer `GET /api/solicitudes`, `GET /api/solicitudes/{radicado}` y la descarga de anexos en `solicitud/SolicitudController.java`
- [X] T023 [US2] Implementar en el frontend las pantallas Mis solicitudes y Detalle (estado, línea de tiempo, anexos y pago)

**Punto de control**: HU1 y HU2 funcionan de forma independiente.

---

## Fase 5: Historia de usuario 3 - Revisar, aprobar o rechazar (P3)

### HT-04 · Revisando solicitudes con reglas de transición

- **Descripción**: el funcionario ve la bandeja, pasa solicitudes a En revisión y las aprueba o
  rechaza con motivo; cada cambio deja una actuación.
- **DoR**: DoR común; HT-03 terminada; decisiones de negocio sobre rechazo y fecha de revisión
  registradas en la spec.
- **Criterios de aceptación** (escenarios 1 a 11 de la HU3):
  1. Radicada → En revisión → Aprobada: fecha de revisión registrada solo al aprobar; 2 actuaciones
     nuevas con el funcionario.
  2. En revisión → Rechazada con motivo: fecha de revisión y motivo visibles para el ciudadano.
  3. Aprobar o rechazar desde Radicada, cualquier cambio desde un estado final y estado esperado
     distinto al real → 409 y 0 actuaciones nuevas.
  4. Rechazar sin motivo (o con menos de 10 caracteres) → 400.
  5. Ciudadano en la bandeja o intentando una transición → 403.
  6. Un `UPDATE` sobre `actuacion` falla en la base.
- **DoD**: DoD común; prueba unitaria de la máquina de estados sin base de datos.

- [X] T024 [P] [US3] Escribir `backend/src/test/java/com/sysman/tramites/solicitud/SolicitudTransicionesTest.java` (máquina de estados, sin base de datos)
- [X] T025 [P] [US3] Escribir `backend/src/test/java/com/sysman/tramites/solicitud/RevisionSolicitudIT.java` con los criterios 1 a 6
- [X] T026 [US3] Implementar las transiciones en `solicitud/EstadoSolicitud.java` y `solicitud/Solicitud.java`
- [X] T027 [US3] Implementar `solicitud/RevisionService.java` y `solicitud/BandejaController.java`
- [X] T028 [US3] Implementar en el frontend la bandeja con filtro y el detalle con acciones, motivo obligatorio y manejo de 409, con su prueba en Vitest

**Punto de control**: HU1 a HU3 funcionan de forma independiente.

---

## Fase 6: Historia de usuario 4 - Pago sin duplicados (P4)

### HT-05 · Registrando la confirmación de pago de forma idempotente

- **Descripción**: la pasarela simulada notifica el pago por un webhook firmado; el portal lo aplica
  una sola vez y registra duplicados y novedades.
- **DoR**: DoR común; HT-02 terminada; formato del webhook y secreto de demostración definidos.
- **Criterios de aceptación** (escenarios 1 a 10 de la HU4):
  1. Confirmación válida → liquidación PAGADA, 1 actuación PAGO_CONFIRMADO, respuesta `APLICADA`.
  2. La misma confirmación repetida → `duplicada: true`, 1 solo pago y 1 sola actuación.
  3. 10 confirmaciones idénticas simultáneas → exactamente 1 aplicada.
  4. Firma ausente o inválida → 401 y 0 filas nuevas.
  5. Referencia inexistente, valor distinto, misma transacción con otros datos, segundo pago y pago
     de solicitud rechazada → `NOVEDAD` con su motivo; la liquidación no cambia.
  6. Pago rechazado por la pasarela → `RECHAZO_REGISTRADO`; la liquidación sigue PENDIENTE.
- **DoD**: DoD común; recorrido de duplicado demostrable desde la pasarela simulada.

- [X] T029 [P] [US4] Escribir `backend/src/test/java/com/sysman/tramites/pago/FirmaPasarelaTest.java`
- [X] T030 [P] [US4] Escribir `backend/src/test/java/com/sysman/tramites/pago/ConfirmacionPagoIT.java` con los criterios 1 a 6
- [X] T031 [US4] Implementar `pago/Liquidacion.java`, `pago/ConfirmacionPago.java` y sus repositorios
- [X] T032 [US4] Implementar `pago/FirmaPasarela.java`, `pago/ProcesadorConfirmacionPago.java` y `pago/ConfirmacionPagoController.java`
- [X] T033 [US4] Implementar `simulador/SimuladorPasarelaService.java` y `simulador/SimuladorPasarelaController.java`
- [X] T034 [US4] Implementar en el frontend la pantalla de pasarela simulada con aprobar, rechazar y reenviar

**Punto de control**: las cuatro historias funcionan.

---

## Fase 7: Cierre

### HT-06 · Empaquetando y ejecutando con un comando

- **Descripción**: imagen Docker, Docker Compose y CI para levantar y probar desde cero.
- **DoR**: DoR común; HT-02 a HT-05 terminadas.
- **Criterios de aceptación**: `docker compose up --build` levanta la aplicación con datos de demo
  en `http://localhost:8080`; `./mvnw verify` pasa en local y en GitHub Actions (SC-008).
- **DoD**: DoD común.

- [X] T035 Crear `Dockerfile` multi-etapa y `docker-compose.yml` con PostgreSQL 17, volúmenes y healthcheck
- [X] T036 [P] Crear `.github/workflows/ci-desafio-b.yml` en la raíz del repositorio con `./mvnw verify`

### HT-07 · Documentando para que otro equipo continúe

- **Descripción**: plan del reto, arquitectura con diagramas, reglas con su prueba, pruebas, guía de
  operación y bitácora de IA con costos.
- **DoR**: DoR común; HT-06 terminada.
- **Criterios de aceptación**: cada regla del trámite enlaza su requisito, HT y prueba; una persona
  ajena levanta y prueba el sistema solo con la guía en menos de 15 minutos (SC-008).
- **DoD**: DoD común.

- [X] T037 [P] Escribir `docs/PLAN_DESAFIO_B.md` (Bloque 1, alcance, arquitectura, integraciones, papel de la IA, herramientas, costos y evidencias para producción)
- [X] T038 [P] Crear diagramas en `docs/diagramas/` (arquitectura, secuencias de radicación y pago, despliegue en Azure)
- [X] T039 [P] Escribir `docs/REGLAS.md`, `docs/PRUEBAS.md` y `docs/OPERACION.md`
- [X] T040 Actualizar `README.md` y `docs/BITACORA_IA.md` con el consumo y los errores detectados

---

## Fase 8: Convergencia (hallazgos de `/speckit-analyze` y de la revisión)

Tareas agregadas después de implementar, a partir del [análisis de consistencia](checklists/analisis.md)
y de la revisión manual. Siguen el DoD común.

- [X] T041 Conectar al build las compuertas de calidad de la constitución: formato Java (spring-javaformat), advertencias del compilador como error (`-Xlint:all`) y lint del frontend (oxlint) en `backend/pom.xml`
- [X] T042 [P] [US1] Escribir `backend/src/test/java/com/sysman/tramites/solicitud/RadicacionAtomicaIT.java`: si falla el almacenamiento de un anexo no queda nada guardado y el reintento funciona (caso de borde de la spec, FR-010)
- [X] T043 [P] Escribir `backend/src/test/java/com/sysman/tramites/web/EntregaSpaIT.java` como regresión del error de entrega de la SPA encontrado en la revisión manual
- [X] T044 [P] [US4] Escribir `backend/src/test/java/com/sysman/tramites/RecorridoHttpIT.java`: CSRF y pago duplicado sobre HTTP real, como el navegador
- [X] T045 Fijar versiones exactas de las imágenes Docker (PostgreSQL, Maven y JRE) en `Dockerfile`, `docker-compose.yml` y Testcontainers

---

## Dependencias y orden

- Fase 1 → Fase 2 → HU1 → (HU2, HU3 y HU4 pueden avanzar en paralelo sobre HU1) → Fase 7 → Fase 8.
- Dentro de cada historia: pruebas primero (deben fallar), luego modelo, servicio, controlador e
  interfaz.
- Paralelismo con el equipo: el senior toma HT-01, HT-04 y HT-05 (seguridad, estados e
  idempotencia); el junior toma las pantallas de HT-02 y HT-03; QA escribe las pruebas `*IT` desde
  los criterios; el líder revisa y opera el agente.
