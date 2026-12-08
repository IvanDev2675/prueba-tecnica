# Reglas del trámite y su verificación

Cada regla vive en código determinista y, cuando aplica, en una restricción de PostgreSQL. Ninguna
depende de un modelo de IA ni de la interfaz: el frontend solo repite algunas validaciones para dar
una mejor experiencia.

Rutas del código relativas a `backend/src/main/java/com/sysman/tramites/`; pruebas en
`backend/src/test/java/com/sysman/tramites/`. Requisitos en
[spec.md](../../specs/001-portal-tramites-mosquera/spec.md).

| # | Regla | Requisito · HT | Dónde se aplica | Pruebas |
|---|---|---|---|---|
| R1 | Se exige de 1 a 5 anexos PDF, JPG o PNG de hasta 5 MB, verificados por su contenido | FR-009 · HT-02 | `anexo/ValidadorAnexos`, `anexo/DetectorTipoArchivo`; `CHECK` de tipo y tamaño en `anexo` | `ValidadorAnexosTest` (10), `DetectorTipoArchivoTest` (5), `RadicacionIT.sinAnexosNoSeCreaLaSolicitudNiSeConsumeRadicado`, `RadicacionIT.anexosInvalidosSeRechazanSinCrearNada` |
| R2 | El predio debe estar asociado al ciudadano; si no existe o es ajeno, el mensaje es el mismo | FR-006, FR-007 · HT-02 | `solicitud/RadicacionService` (consulta por propietario) | `RadicacionIT.predioAjenoEInexistenteRespondenConElMismoMensaje`, `RadicacionIT.elCiudadanoPuedeEscribirElNumeroPredialEnLugarDeSeleccionarlo` |
| R3 | Sin autorización de tratamiento de datos no se radica | FR-008, NFR-002 · HT-02 | `@AssertTrue` en `RadicarSolicitudRequest`; `autorizacion_datos_en NOT NULL` | `RadicacionIT.sinAutorizacionDeDatosNoSeRadica` |
| R4 | La radicación es completa o nula: solicitud, anexos, actuación y liquidación | FR-010 · HT-02 | `@Transactional` en `RadicacionService` y limpieza de archivos al revertir | `RadicacionIT.radicacionValidaCreaRadicadoEstadoActuacionYLiquidacion`, `RadicacionIT.anexosInvalidosSeRechazanSinCrearNada`, `RadicacionAtomicaIT` (fallo del disco a mitad de la radicación) |
| R5 | El radicado `MOS-AAAA-NNNNNN` es único y nunca se repite | FR-011 · HT-02 | Secuencia `radicado_seq`; `UNIQUE` y `CHECK` de formato | `GeneradorRadicadoTest` (2), `RadicacionIT.diezRadicacionesSimultaneasObtienenRadicadosDistintos` |
| R6 | Reenviar el mismo formulario no crea otra solicitud | FR-012 · HT-02 | `UNIQUE (ciudadano_id, clave_idempotencia)` y recuperación en `SolicitudController` | `RadicacionIT.reenviarElMismoFormularioDevuelveElMismoRadicado`, `RadicacionIT.reenviosSimultaneosDelMismoFormularioCreanUnaSolaSolicitud` |
| R7 | Sin sesión no hay acceso; la identidad y el rol salen solo de la sesión | FR-002, FR-003 · HT-01 | `seguridad/SecurityConfig`, `@AuthenticationPrincipal` | `SeguridadIT.sinSesionLaApiResponde401`, `SeguridadIT.credencialesInvalidasResponden401ConMensajeGenerico`, `SeguridadIT.loginValidoDevuelveElRolYCreaLaSesion` |
| R8 | Solo ciudadanos radican; solo funcionarios ven la bandeja y cambian estados | FR-005 · HT-01 | Reglas por ruta en `SecurityConfig` | `SeguridadIT.unFuncionarioNoPuedeRadicar`, `SeguridadIT.unCiudadanoNoPuedeVerLaBandejaNiCambiarEstados` |
| R9 | Un ciudadano solo ve sus solicitudes y anexos; lo ajeno responde igual que lo inexistente | FR-004, FR-024 · HT-03 | `solicitud/ConsultaSolicitudService` (búsqueda por radicado y dueño) | `ConsultaSolicitudIT.unaSolicitudAjenaRespondeIgualQueUnaInexistente`, `ConsultaSolicitudIT.soloElTitularDescargaSusAnexos`, `ConsultaSolicitudIT.laListaSoloTieneSolicitudesPropiasDeLaMasRecienteALaMasAntigua` |
| R10 | Solo se permiten Radicada → En revisión → Aprobada o Rechazada; los estados finales no cambian | FR-018 · HT-04 | `solicitud/EstadoSolicitud`, `solicitud/Solicitud`; `CHECK` de estado | `SolicitudTransicionesTest` (9), `RevisionSolicitudIT.transicionesNoPermitidasResponden409SinCrearActuaciones` |
| R11 | La fecha de revisión se registra con la decisión y solo existe en estados finales | FR-019 · HT-04 | `Solicitud.aprobar` y `Solicitud.rechazar`; `CHECK ck_solicitud_fecha_revision` | `SolicitudTransicionesTest.iniciarRevisionNoRegistraFechaDeRevision`, `SolicitudTransicionesTest.aprobarRegistraLaFechaDeRevisionConLaDecision`, `RevisionSolicitudIT.recorridoCompletoHastaAprobadaConFechaDeRevisionEHistorial` |
| R12 | Rechazar exige un motivo de 10 a 500 caracteres, visible para el ciudadano | FR-021 · HT-04 | `Solicitud.rechazar`; `CHECK ck_solicitud_motivo_rechazo` | `SolicitudTransicionesTest.rechazarSinMotivoSuficienteNoCambiaNada`, `RevisionSolicitudIT.rechazarSinMotivoSuficienteResponde400YNoCambiaNada`, `RevisionSolicitudIT.rechazarConMotivoDejaElMotivoVisibleParaElCiudadano` |
| R13 | Un cambio solo se aplica si la solicitud sigue en el estado que vio el funcionario | FR-022 · HT-04 | `estadoEsperado` en `RevisionService` y `@Version` | `RevisionSolicitudIT.siElEstadoCambioMientrasSeRevisabaResponde409`, `RevisionSolicitudIT.dosFuncionariosALaVezSoloAplicanUnCambio` |
| R14 | Cada acción deja una actuación que no se puede modificar ni borrar | FR-023 · HT-04 | `Solicitud` registra actuaciones; trigger `tg_actuacion_inmutable` | `RevisionSolicitudIT.lasActuacionesNoSePuedenModificarNiBorrarEnLaBaseDeDatos`, `SolicitudTransicionesTest.radicarDejaRadicadaConActuacionYSinFechaDeRevision` |
| R15 | Solo la pasarela confirma pagos: firma HMAC-SHA256 obligatoria | FR-027 · HT-05 | `pago/FirmaPasarela`, `pago/ConfirmacionPagoController` | `FirmaPasarelaTest` (4), `ConfirmacionPagoIT.unaConfirmacionSinFirmaValidaSeRechazaSinRegistrarNada`, `ConfirmacionPagoIT.unCuerpoFirmadoPeroMalFormadoResponde400` |
| R16 | Una confirmación se aplica como máximo una vez; las inconsistencias quedan como novedad | FR-028, FR-029 · HT-05 | `pago/ProcesadorConfirmacionPago` (candados), índice único parcial `uq_confirmacion_aplicada` | `ConfirmacionPagoIT` (los 11), `RecorridoHttpIT.ciudadanoRadicaPagaYLaConfirmacionReenviadaNoDuplicaElPago` |

**Regla de negocio explícita sobre el pago:** el pago verificado se muestra al ciudadano y al
funcionario, pero no condiciona la aprobación (FR-020). Lo comprueba
`RevisionSolicitudIT.recorridoCompletoHastaAprobadaConFechaDeRevisionEHistorial`, que aprueba una
solicitud con la liquidación pendiente.

**Protección CSRF** (complementa R7): `SeguridadIT.sinTokenCsrfNoSeAceptanCambios`,
`RecorridoHttpIT.laSesionEmiteUnaCookieCsrfLegibleParaLaSpa` y
`RecorridoHttpIT.sinElEncabezadoCsrfElLoginSeRechaza`.

## Cambios a estas reglas

Un cambio de regla lo aprueba la persona de negocio, se registra en la sección Clarifications de la
spec y entra por pull request con su prueba actualizada antes del código. La IA puede proponer el
cambio, pero no aprobarlo (constitución, Gobierno).
