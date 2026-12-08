# Constitución del Portal de Trámites de Mosquera

Alcance: prototipo del Desafío B en `Desafio-B/` y sus especificaciones en `specs/`. El Desafío A
es documentación independiente y no está gobernado por este documento.

## Principios fundamentales

### I. Especificación aprobada antes del código

- Ningún código de aplicación se genera ni se escribe sin `spec.md`, `plan.md` y `tasks.md`
  revisados por el líder técnico y con los requisitos del trámite aprobados por la persona de
  negocio.
- Cada historia técnica (HT) MUST tener título, descripción, Definition of Ready (DoR), criterios
  de aceptación medibles y Definition of Done (DoD).
- Un supuesto no confirmado MUST quedar escrito como supuesto en la especificación; el agente de
  IA no completa requisitos por su cuenta.

Razón: el agente de código produce rápido; sin una especificación aprobada produce rápido lo
incorrecto.

### II. Reglas del trámite deterministas en el servidor (NO NEGOCIABLE)

- Las reglas del trámite MUST implementarse en el backend con código determinista y,
  cuando aplique, reforzarse con restricciones de PostgreSQL: anexo obligatorio, predio del
  ciudadano, transiciones de estado, autorización por rol y propiedad, e idempotencia de la
  confirmación de pago.
- El frontend MAY validar para mejorar la experiencia, pero el servidor MUST validar de nuevo
  y nunca confiar en identificadores, roles o estados enviados por el cliente.
- El portal MUST NOT incluir agentes, modelos ni funciones de IA en tiempo de ejecución.

Razón: estas reglas definen si un trámite es válido; deben ser verificables, auditables y
repetibles.

### III. Pruebas como puerta de aceptación (NO NEGOCIABLE)

- Las pruebas automatizadas MUST derivarse de los criterios de aceptación y escribirse antes o
  junto con la implementación de cada HT.
- Cada regla del Principio II MUST tener al menos una prueba del caso válido y una del caso
  rechazado.
- El código generado con IA solo se integra si toda la suite pasa y una persona lo revisó en
  un pull request. La IA no aprueba ni fusiona cambios.
- Está prohibido debilitar, omitir o borrar pruebas para que el código pase sin aprobación
  explícita del líder técnico, registrada en el pull request.

Razón: la prueba, no la confianza en el modelo, decide si el código generado entra.

### IV. Solo código y datos ficticios hacia la IA

- A los servicios de IA solo se envían código del repositorio, especificaciones y datos
  ficticios.
- MUST NOT enviarse datos personales reales, documentos de identidad, anexos reales,
  credenciales ni secretos.
- Los datos semilla MUST ser evidentemente ficticios y los registros (logs) MUST NOT contener
  contenido de anexos ni datos personales completos.

Razón: un trámite municipal maneja datos personales protegidos; la herramienta de construcción
no debe convertirse en un canal de fuga.

### V. Simplicidad con buenas prácticas

- Arquitectura de monolito modular organizado por funcionalidad, con capas controller, service,
  repository y DTO. Sin microservicios ni arquitectura hexagonal.
- SOLID se aplica donde aporta: una responsabilidad clara por clase, dependencias inyectadas y
  explícitas, e interfaces solo cuando exista más de una implementación real o un simulador.
- Toda dependencia o abstracción nueva MUST justificarse en `plan.md`; lo que no se necesita
  para los criterios de aceptación no se construye.

Razón: el objetivo es un prototipo claro y verificable que otro equipo pueda continuar, no una
demostración de patrones.

### VI. Trazabilidad y costo de IA medido

- Cada sesión de construcción asistida por IA MUST registrarse en `Desafio-B/docs/BITACORA_IA.md`
  con fecha, herramienta, modelo, HT, consumo y resultado de la revisión.
- Cuando una prueba rechace código generado por IA, MUST registrarse el caso: HT, prueba,
  fallo observado y corrección. Una falla provocada deliberadamente se registra como simulación.
- El costo de construir con IA MUST reportarse separado del costo de operar el portal, que es
  USD 0 en IA porque el portal no usa IA.
- Cada requisito MUST poder seguirse hasta su HT y su prueba.

Razón: liderar con IA implica demostrar qué hizo la IA, cuánto costó y cómo se verificó.

## Restricciones técnicas y de seguridad

- Stack acordado: Java 17 con Spring Boot 3, React con TypeScript, PostgreSQL y Docker Compose.
  El frontend compilado se sirve desde Spring Boot para tener una sola aplicación desplegable.
- La base de datos se crea y evoluciona solo con migraciones SQL versionadas (Flyway); nunca
  con cambios manuales.
- El dinero se representa con tipos decimales (`NUMERIC` en PostgreSQL y `BigDecimal` en Java),
  nunca con punto flotante.
- Las contraseñas se almacenan con hash; los secretos y la configuración por ambiente se
  inyectan por variables de entorno y nunca se versionan.
- Los anexos se guardan fuera de la base de datos, en almacenamiento privado, y se validan por
  tipo y tamaño en el servidor.
- Los errores de la API usan un formato consistente y no exponen trazas internas.
- La ejecución local MUST ser reproducible desde cero con documentación verificada. La
  configuración MUST ser compatible con un despliegue futuro en Azure, sin exigirlo para la
  demostración.
- Las versiones de herramientas y dependencias se fijan explícitamente.

## Flujo de trabajo y puertas de calidad

- Flujo Spec Kit: `/speckit-constitution` → `/speckit-specify` → `/speckit-clarify` →
  `/speckit-plan` → `/speckit-tasks` → `/speckit-analyze` → `/speckit-implement` por HT →
  `/speckit-converge`.
- Las instrucciones permanentes para el agente de código viven en `AGENTS.md` en la raíz y
  remiten a esta constitución.
- Revisión humana: el desarrollador senior revisa los pull requests del junior; el líder técnico
  revisa los del senior y los cambios a reglas del trámite, seguridad y migraciones. QA verifica
  la evidencia de los criterios de aceptación.
- Puertas de integración: compilación, formato y análisis estático, pruebas unitarias, pruebas de
  integración contra PostgreSQL real y pruebas de los recorridos críticos. Si una puerta falla,
  el cambio no se integra.

## Gobierno

- Esta constitución prevalece sobre otras prácticas del proyecto. Todo pull request MUST
  verificar su cumplimiento.
- Las enmiendas se hacen por pull request aprobado por el líder técnico, con versionado
  semántico: MAJOR para eliminar o redefinir principios, MINOR para agregar principios o
  secciones, PATCH para aclaraciones.
- Los cambios a los requisitos del trámite los aprueba la persona de negocio (en producción, la
  dependencia de la Alcaldía responsable del trámite). La IA puede proponer cambios, pero nunca
  aprobarlos.
- La complejidad adicional MUST justificarse en la sección de seguimiento de complejidad de
  `plan.md`.

**Version**: 1.0.0 | **Ratified**: 2026-12-08 | **Last Amended**: 2026-12-08
