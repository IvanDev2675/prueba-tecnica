# Investigación y decisiones técnicas

Cada decisión sigue el formato Decisión / Razón / Alternativas. Son los ADR del prototipo.

## D1. Backend: Java 17 + Spring Boot 4.1.3

- **Decisión**: Spring Boot 4.1.3 (rama 4.1 con parches), generado con Spring Initializr.
- **Razón**: Java es el stack de Sysman (Desafío A), el equipo lo mantiene sin curva de
  aprendizaje y Spring cubre seguridad, transacciones y validación sin código propio. La rama 4.x
  es la vigente; la 4.1 tiene tres versiones de parches.
- **Alternativas**: Spring Boot 4.2.0 (recién publicada, menos madura); Node/NestJS o .NET
  (rompen la coherencia con el stack de Sysman).

## D2. Frontend: React 19 + TypeScript + Vite + Tailwind CSS, servido por Spring Boot

- **Decisión**: SPA React compilada por Vite e incluida en el JAR; un solo artefacto desplegable.
- **Razón**: interfaz moderna y clara para el ciudadano; TypeScript reduce errores de contrato con
  la API; servirla desde Spring evita CORS y un segundo despliegue.
- **Alternativas**: Thymeleaf (más simple, menos atractivo); SPA en un despliegue separado (más
  infraestructura sin beneficio para el prototipo).

## D3. PostgreSQL 17 + Flyway

- **Decisión**: esquema en `db/migration` (versionado) y datos de demostración en `db/demo` como
  migración repetible e idempotente que se desactiva en producción.
- **Razón**: PostgreSQL es el destino del Desafío A y tiene servicio administrado en Azure. Flyway
  hace la base reproducible desde cero sin pasos manuales; sin DBA, los scripts se revisan en pull
  request como cualquier código.
- **Alternativas**: `ddl-auto` de Hibernate (no deja scripts revisables); Liquibase (más verboso).

## D4. Autenticación por sesión con cookie y CSRF

- **Decisión**: login JSON que crea una sesión de servidor (`HttpOnly`, `SameSite=Lax`, 30
  minutos) y protección CSRF con cookie `XSRF-TOKEN` y encabezado `X-XSRF-TOKEN`.
- **Razón**: la SPA está en el mismo origen; la sesión es revocable, no expone tokens a JavaScript
  y es lo que Spring Security resuelve de forma estándar.
- **Alternativas**: JWT en el navegador (revocación compleja y riesgo de XSS); proveedor OIDC real
  (fuera del alcance; es la ruta de producción).

## D5. Anexos fuera de la base de datos

- **Decisión**: archivos en almacenamiento privado (volumen local; Azure Blob Storage en
  producción) con nombre interno `solicitud/uuid`; en la base solo metadatos y SHA-256. El tipo se
  verifica por la firma del contenido (`%PDF-`, PNG, JPEG), sin depender de la extensión.
- **Razón**: no infla la base, permite antivirus y retención por separado, y la huella sirve para
  el expediente y la integridad. La detección por firma es determinista y no requiere librerías.
- **Alternativas**: `bytea` en PostgreSQL (respaldos pesados); Apache Tika (dependencia grande para
  tres formatos).

## D6. Radicado con secuencia de PostgreSQL

- **Decisión**: `MOS-AAAA-NNNNNN`, con el consecutivo de una secuencia y el año de radicación en
  hora de Colombia.
- **Razón**: la secuencia es atómica bajo concurrencia; nunca repite números. Puede dejar saltos,
  aceptados en la spec.
- **Alternativas**: `MAX()+1` (duplicados bajo concurrencia); UUID (no es legible para el
  ciudadano).

## D7. Radicación idempotente

- **Decisión**: el formulario genera una clave de idempotencia (UUID) por intento; la base tiene
  `UNIQUE (ciudadano_id, clave_idempotencia)`. Un reenvío devuelve el radicado existente.
- **Razón**: evita solicitudes duplicadas por doble clic o reintento de red (FR-012).

## D8. Máquina de estados en el dominio

- **Decisión**: `EstadoSolicitud` define las transiciones permitidas; la entidad `Solicitud`
  expone `iniciarRevision`, `aprobar` y `rechazar`. El servicio exige el estado esperado y la
  entidad usa `@Version` para cambios concurrentes. La base refuerza que la fecha de revisión y el
  motivo de rechazo solo existan en estados finales.
- **Razón**: la regla se prueba sin base de datos y la base impide estados inconsistentes aunque
  alguien salte el código.

## D9. Confirmación de pago idempotente

- **Decisión**: webhook `POST /api/pagos/confirmaciones` firmado con HMAC-SHA256. El procesamiento
  toma un candado transaccional por identificador de transacción (`pg_advisory_xact_lock`) y otro
  por liquidación (`SELECT … FOR UPDATE`); registra cada recepción; responde 200 con el resultado.
  Índice único parcial: una sola confirmación APLICADA por transacción.
- **Razón**: las pasarelas reintentan; responder 200 evita tormentas de reintentos, el candado
  resuelve la concurrencia y las restricciones de la base son la última garantía.
- **Alternativas**: solo verificar antes de insertar (falla bajo concurrencia); solo restricción
  única (no distingue un duplicado legítimo de datos inconsistentes).

## D10. Pasarela simulada en el mismo despliegue

- **Decisión**: módulo `simulador`, activable por configuración, que firma la notificación y la
  envía por HTTP al webhook del portal. Permite reenviar la misma notificación para demostrar el
  duplicado.
- **Razón**: ejercita el camino real (HTTP + firma), sin depender de un tercero. Se desactiva en
  producción.

## D11. Actuaciones inmutables

- **Decisión**: trigger en PostgreSQL que impide `UPDATE` y `DELETE` sobre `actuacion`.
- **Razón**: el registro de actuaciones es la evidencia del trámite; la inmutabilidad no puede
  depender solo del código.

## D12. Errores con RFC 9457

- **Decisión**: respuestas de error `application/problem+json` con `title`, `status`, `detail` y,
  para validaciones, `errores: [{campo, mensaje}]`. Nunca trazas internas.

## D13. Pruebas y CI

- **Decisión**: JUnit 5 + MockMvc + Testcontainers con PostgreSQL 17 real; Vitest + Testing
  Library; Surefire para unitarias (`*Test`) y Failsafe para integración (`*IT`); GitHub Actions
  ejecuta `./mvnw verify`.
- **Razón**: las reglas dependen de restricciones y concurrencia de PostgreSQL; una base en memoria
  no las reproduciría.

## D14. Ruta a Azure (documentada, no desplegada)

- **Decisión**: Azure Container Apps (aplicación), Azure Database for PostgreSQL Flexible Server,
  Azure Blob Storage (anexos), Azure Key Vault (secretos) y Application Insights (monitoreo).
- **Razón**: el contenedor y la configuración por variables de entorno no cambian entre local y
  Azure. El enunciado no exige despliegue; la demo corre localmente.

## D15. Integración con el expediente y conciliación (diseño)

- **Expediente**: al radicar y en cada actuación, un registro en una tabla de salida (outbox) se
  envía al sistema de gestión documental de la Alcaldía con reintentos; el número de expediente
  vuelve al portal. En el prototipo, la solicitud con sus actuaciones y anexos es el expediente.
- **Conciliación**: un proceso diario compara el reporte de la pasarela con `confirmacion_pago` y
  `liquidacion`; las diferencias y novedades van a una bandeja de revisión humana. En el prototipo
  se registran las novedades; el proceso diario queda fuera.