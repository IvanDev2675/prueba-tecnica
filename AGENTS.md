# Instrucciones para agentes de código

Repositorio con dos retos de liderazgo técnico con IA. `Desafio-A/` es un plan documental: no
modificar su plan sin una solicitud explícita. `Desafio-B/` contiene el portal de trámites de la
Alcaldía de Mosquera (ficticio).

## Antes de escribir código

- Leer la constitución: [.specify/memory/constitution.md](.specify/memory/constitution.md).
- Leer la funcionalidad activa indicada en `.specify/feature.json`: `spec.md`, `plan.md` y
  `tasks.md`.
- Implementar solo tareas aprobadas de `tasks.md`. Si falta un requisito o una regla es ambigua,
  detenerse y preguntar; no inventar reglas del trámite.

## Reglas no negociables

- Las reglas del trámite viven en el backend con código determinista y pruebas del caso válido y
  del rechazado: anexo obligatorio, predio del ciudadano, transiciones de estado, motivo obligatorio
  al rechazar, idempotencia de la confirmación de pago y acceso por rol y propietario.
- Nunca confiar en identificadores, roles o estados enviados por el navegador.
- Escribir o actualizar primero las pruebas derivadas de los criterios de aceptación. No debilitar,
  omitir ni borrar pruebas para que el código pase.
- Usar solo datos evidentemente ficticios. Nunca datos personales reales, anexos reales,
  credenciales ni secretos.
- No agregar funciones de IA al portal.
- No agregar dependencias, capas ni patrones que no estén justificados en `plan.md`.

## Al terminar una tarea

- Ejecutar la suite de pruebas completa; los comandos se documentan en
  [Desafio-B/README.md](Desafio-B/README.md) cuando exista el código.
- Marcar la tarea en `tasks.md` y registrar la sesión en
  [Desafio-B/docs/BITACORA_IA.md](Desafio-B/docs/BITACORA_IA.md). Si una prueba rechazó código
  generado, registrar el caso en la sección de errores detectados.
