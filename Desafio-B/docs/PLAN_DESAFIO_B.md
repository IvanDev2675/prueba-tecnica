# Desafío B — Plan de ejecución: portal municipal de trámites y pagos (Mosquera)

**Prueba técnica Líder Técnico de IA · Sysman S.A.S.**

> **Idea central.** El portal **no usa IA**: la IA es la forma de **construirlo**, aplicada con
> método. Primero se especifica (Spec Kit e historias técnicas con criterios medibles), después el
> agente de código genera el código y **las pruebas deciden si entra**. Las reglas del trámite
> viven en código determinista y en la base de datos, nunca en un modelo.

---

## 0. Resumen ejecutivo

| Pregunta del Bloque 1 | Respuesta corta | Sección |
|---|---|---|
| ¿Qué se entrega primero? | La **especificación aprobada** (alcance, reglas, criterios de aceptación medibles e historias técnicas con DoR y DoD) y, sobre ella, el **recorrido vertical radicar → consultar con acceso restringido** funcionando con sus pruebas. El riesgo del trámite está en las reglas y en los permisos, no en las pantallas. | 1 |
| ¿Cómo se organiza el equipo? | Líder técnico de IA, desarrollador senior, desarrollador junior, QA y la persona de negocio. El líder opera Spec Kit y el agente; el senior toma seguridad, estados e idempotencia; el junior, pantallas; QA convierte criterios en pruebas; negocio aprueba requisitos. Sin DBA: las migraciones se revisan en pull request. | 2 |
| ¿Qué evidencias se exigen para producción? | 100 % de criterios críticos automatizados en verde, cero hallazgos críticos o altos de seguridad, integraciones reales probadas en sandbox, conciliación de pagos sin diferencias, carga y restauración ensayadas, y aprobación del negocio (UAT). | 9 |

**Qué hay en este repositorio** (prototipo ejecutable con datos ficticios):

| Recorrido del enunciado | Estado | Evidencia |
|---|---|---|
| El ciudadano se identifica, selecciona o escribe su predio, diligencia, adjunta y envía | Funciona | `RadicacionIT` (9 pruebas) |
| El portal genera un radicado y permite consultar el estado | Funciona | `ConsultaSolicitudIT` (5) |
| El funcionario ve la solicitud y la pasa a En revisión; la aprueba o rechaza con fecha de revisión | Funciona | `RevisionSolicitudIT` (8), `SolicitudTransicionesTest` (9) |
| Acceso restringido (rúbrica) | Funciona | `SeguridadIT` (7), `ConsultaSolicitudIT` |
| Confirmación de pago duplicada (rúbrica) | Funciona, incluso con 10 entregas simultáneas | `ConfirmacionPagoIT` (11), `RecorridoHttpIT` (3) |

**114 pruebas automatizadas y las compuertas de formato y análisis estático en verde con un solo comando** (`./mvnw verify`) y el recorrido revisado
en el navegador sobre Docker ([capturas](evidencias/)).

Cómo levantarlo y el guion de la demo: [OPERACION.md](OPERACION.md).

### Supuestos adoptados

| Supuesto | Decisión en el prototipo |
|---|---|
| Identificación | Cuentas de demostración (correo y contraseña). En producción, el proveedor de identidad de la Alcaldía. |
| Predios | Copia ficticia del catastro; un predio puede tener varios propietarios. |
| Trámite | Tipos de modificación, requisitos de anexos (1 a 5 archivos PDF/JPG/PNG de hasta 5 MB) y valor (COP 125.000) ficticios, a validar por la Alcaldía. |
| Expediente | La solicitud con sus actuaciones y anexos es el expediente; la integración con gestión documental se diseña (sección 4.4). |
| Pago | Pasarela simulada que notifica por webhook firmado, como una real. |

### Contradicciones del enunciado y cómo se resolvieron

| Contradicción | Decisión | Dónde quedó |
|---|---|---|
| El recorrido mínimo pide pasar a **En revisión**; la descripción pide **aprobar actualizando la fecha de revisión**. | Se implementan ambos: Radicada → En revisión → Aprobada (o Rechazada con motivo). La fecha de revisión se registra con la decisión del funcionario; el paso a En revisión queda con su fecha en el historial. | [spec.md · Clarifications](../../specs/001-portal-tramites-mosquera/spec.md) |
| La rúbrica exige la **confirmación de pago duplicada**, pero el recorrido mínimo no incluye pago. | El pago se modela como la liquidación de la solicitud, con pasarela simulada y confirmación idempotente. **No condiciona la aprobación**, porque el enunciado no lo pide; el funcionario sí ve el pago verificado. | FR-020 y FR-025 a FR-030 |

La decisión del pago se tomó, se revisó contra el enunciado y se corrigió; ambas versiones quedan
registradas en la spec. Así se ve en la práctica quién aprueba un cambio de requisito (sección 5.3).

---

## 1. Qué se entrega primero: fases y entregables

```mermaid
flowchart LR
  F0[Fase 0<br/>Especificación] --> F1[Fase 1<br/>Recorrido vertical]
  F1 --> F2[Fase 2<br/>Gestión y pagos]
  F2 --> F3[Fase 3<br/>Integraciones reales]
  F3 --> F4[Fase 4<br/>Piloto y producción]
```

| Fase | Entregables | Criterio de salida |
|---|---|---|
| **0. Especificación** | Constitución, `spec.md`, `plan.md`, modelo de datos, contrato de API y `tasks.md` con 7 historias técnicas; decisiones de negocio registradas. | El negocio aprueba los criterios; la checklist de calidad de la spec está en verde. |
| **1. Recorrido vertical** | HT-01 a HT-03: base, radicación y consulta con acceso restringido, ejecutable con Docker. | Pruebas de las historias 1 y 2 en verde; demo al negocio. |
| **2. Gestión y pagos** | HT-04 y HT-05: revisión con estados y pago idempotente; HT-06 y HT-07: empaquetado, CI y documentación. | Pruebas de las historias 3 y 4, incluida la concurrencia, en verde. |
| **3. Integraciones reales** | Identidad, expediente (gestión documental), pasarela en sandbox, conciliación diaria, antivirus de anexos y ambiente de preproducción en Azure. | Pruebas de contrato con cada integración, de carga y de seguridad. |
| **4. Piloto y producción** | UAT con funcionarios, piloto con un grupo de ciudadanos y corte. | Evidencias de la sección 9. |

**Este repositorio cubre las fases 0, 1 y 2.**

**Por qué la especificación va primero:** el agente de código escribe rápido, pero sin una
especificación aprobada escribe rápido lo incorrecto. La spec es además el insumo de las pruebas y
del presupuesto de IA.

---

## 2. Organización del equipo

| Rol | Responsabilidad |
|---|---|
| **Líder técnico de IA** | Opera Spec Kit y el agente de código; mantiene `AGENTS.md` y la constitución; controla el presupuesto de IA; revisa los pull requests del senior y todo cambio a reglas, seguridad o migraciones; decide el go/no-go técnico. |
| **Desarrollador senior** | HT-01 (seguridad y base), HT-04 (estados) y HT-05 (idempotencia del pago); modelo de datos y migraciones; revisa los pull requests del junior. |
| **Desarrollador junior** | Pantallas de HT-02 y HT-03 guiado por el contrato de API; pruebas de interfaz. |
| **QA** | Convierte los criterios de aceptación en pruebas antes del código (`*IT`); casos negativos de acceso y pago; arma el paquete de evidencias de cada fase. |
| **Persona de negocio (cliente)** | Responde las aclaraciones; aprueba los criterios de aceptación, los cambios de requisitos y la UAT. |

**Sin DBA:** el esquema solo cambia con scripts Flyway versionados y revisados en pull request
por el senior y el líder; la base de producción es un servicio administrado (Azure Database for
PostgreSQL) con respaldos automáticos; antes de producción se asigna un responsable de operación de
la base y se ensaya una restauración.

**Forma de trabajo**
- Todo código generado con IA entra por pull request con revisión humana. La IA no aprueba ni fusiona.
- Cada HT trabaja en su rama; CI ejecuta `./mvnw verify` y bloquea si algo falla.
- Demo semanal al negocio con las métricas: criterios en verde, errores atrapados y costo de IA por HT.

---

## 3. Alcance inicial

### 3.1 Qué necesita el ciudadano en cada recorrido

| Recorrido | Qué necesita | Qué obtiene |
|---|---|---|
| Identificarse | Su cuenta (en producción, identidad digital) | Sesión de 30 minutos |
| Radicar | Un predio asociado (lo selecciona o escribe el número predial), tipo de modificación, descripción (20 a 1.000 caracteres), área en m², 1 a 5 soportes PDF/JPG/PNG de hasta 5 MB y autorización de tratamiento de datos | Radicado `MOS-AAAA-NNNNNN`, estado Radicada y liquidación |
| Consultar | Su sesión; opcionalmente el radicado | Estado, fecha de revisión, motivo si fue rechazada, anexos, pago e historial |
| Pagar | La referencia y el valor de su liquidación | Pago verificado en su solicitud |

### 3.2 Qué ve el funcionario

- **Bandeja**: todas las solicitudes, de la más antigua a la más reciente, filtrables por estado,
  con el estado del pago visible.
- **Detalle**: solicitante, predio, formulario, anexos descargables, pago verificado e historial
  con quién hizo cada actuación.
- **Acciones según el estado**: iniciar revisión; aprobar; rechazar con motivo obligatorio.

### 3.3 Información que se intercambia con la Alcaldía

| Origen → destino | Información | Momento |
|---|---|---|
| Portal → expediente | Radicado, fecha, solicitante, predio, tipo, descripción, área, anexos con huella SHA-256 y autorización de datos | Al radicar |
| Expediente → portal | Número de expediente, cambios de estado, fecha de revisión, observaciones | Durante la revisión |
| Catastro → portal | Predios y propietarios | Consulta o sincronización |
| Pasarela → portal | Referencia, transacción, valor, fecha y resultado | Al pagar |
| Portal → tesorería | Pagos confirmados y novedades para conciliación | Corte diario |

**Fuera del prototipo:** integraciones reales, autorregistro, notificaciones, devolución para
corrección, devolución de dinero, conciliación diaria automatizada, antivirus y firma electrónica.
Detalle completo en [spec.md](../../specs/001-portal-tramites-mosquera/spec.md).

---

## 4. Arquitectura e integraciones

### 4.1 Arquitectura (fuente editable: [diagramas/arquitectura.mmd](diagramas/arquitectura.mmd))

![Arquitectura](diagramas/arquitectura.png)

**Monolito modular**: un solo contenedor sirve la SPA React y la API Spring Boot, organizada por
funcionalidad (`solicitud`, `anexo`, `pago`, `seguridad`…) con capas controller, service, repository
y DTO. Sin microservicios ni arquitectura hexagonal: el tamaño del trámite no lo justifica. Las
líneas punteadas son integraciones que en el prototipo están simuladas.

| Componente | Decisión | Por qué |
|---|---|---|
| Backend | Java 17 + Spring Boot 4.1 | Stack de Sysman; seguridad, transacciones y validación estándar. |
| Frontend | React 19 + TypeScript + Tailwind, servido por Spring Boot | Interfaz clara para el ciudadano; un solo despliegue, sin CORS. |
| Base de datos | PostgreSQL 17 + Flyway | Mismo destino del Desafío A; scripts revisables y reproducibles. |
| Sesión | Cookie `HttpOnly` + CSRF | Mismo origen; revocable; no expone tokens a JavaScript. |

Las decisiones completas, con alternativas descartadas, están en
[research.md](../../specs/001-portal-tramites-mosquera/research.md).

### 4.2 Anexos

- Se validan **por su contenido** (firma de PDF, JPG o PNG), no por la extensión: un ejecutable
  renombrado como `.pdf` se rechaza.
- Se guardan **fuera de la base**, en almacenamiento privado (volumen local; Azure Blob Storage en
  producción) con un nombre interno; en la base quedan los metadatos y la huella SHA-256 para el
  expediente.
- La radicación es **todo o nada**: si la transacción falla, los archivos escritos se borran.

**Secuencia de radicación** (fuente: [diagramas/secuencia-radicacion.mmd](diagramas/secuencia-radicacion.mmd))

![Secuencia de radicación](diagramas/secuencia-radicacion.png)

### 4.3 Registro de actuaciones

Cada radicación, cambio de estado y pago confirmado crea una **actuación** con fecha, actor, rol,
estados anterior y nuevo, y observación. Es la evidencia del trámite: un **trigger de PostgreSQL**
impide modificarla o borrarla, aunque alguien salte el código. El ciudadano ve su historial sin
nombres de funcionarios; el funcionario ve quién hizo cada acción.

### 4.4 Integración con el expediente de la entidad (diseño para producción)

1. Al radicar y en cada actuación, la misma transacción escribe un evento en una tabla de salida
   (*outbox*).
2. Un proceso envía los eventos al sistema de gestión documental de la Alcaldía con reintentos e
   idempotencia por radicado.
3. El número de expediente vuelve al portal y se muestra al ciudadano.

Con esto, el portal no pierde eventos si el sistema documental está caído. En el prototipo, el
registro de la solicitud con sus actuaciones y anexos cumple el papel del expediente.

### 4.5 Registro y conciliación de la confirmación del pago

**Registro (implementado)** — fuente: [diagramas/secuencia-pago.mmd](diagramas/secuencia-pago.mmd)

![Secuencia de pago](diagramas/secuencia-pago.png)

1. La pasarela envía la confirmación al webhook con una **firma HMAC-SHA256**; sin firma válida
   responde 401 y no se registra nada.
2. Un **candado por transacción** y otro **por liquidación** serializan las entregas simultáneas.
3. Cada recepción queda en `confirmacion_pago` con su resultado: `APLICADA`, `DUPLICADA`, `NOVEDAD`
   (con motivo) o `RECHAZO_REGISTRADO`.
4. La base garantiza **una sola confirmación aplicada por transacción** (índice único parcial).
5. La respuesta siempre es 200 cuando la firma es válida, para que la pasarela no reintente sin fin.

**Conciliación (diseño para producción):** un proceso diario compara el reporte de la pasarela con
`confirmacion_pago` y `liquidacion`. Pagado en la pasarela y no registrado: se aplica con aprobación
humana. Registrado y no reportado: se investiga. Segundo pago o valor distinto: novedad para
devolución. El prototipo ya registra esas novedades.

### 4.6 Despliegue en Azure (referencia; la demo corre local)

Fuente editable: [diagramas/despliegue-azure.mmd](diagramas/despliegue-azure.mmd)

![Despliegue en Azure](diagramas/despliegue-azure.png)

El enunciado no exige desplegar. El contenedor y su configuración por variables de entorno son los
mismos en local y en Azure: Container Apps (aplicación), PostgreSQL Flexible Server, Blob Storage
(anexos), Key Vault (secretos), Application Insights (monitoreo) y Front Door con WAF. En Sysman,
el pipeline puede correr en Azure DevOps igual que en GitHub Actions.

---

## 5. Papel de la IA

### 5.1 Dónde acelera la construcción

Fuente editable: [diagramas/flujo-ia.mmd](diagramas/flujo-ia.mmd)

![Flujo de construcción con IA](diagramas/flujo-ia.png)

| Tarea | Cómo se usó la IA | Quién o qué la verificó |
|---|---|---|
| Analizar el enunciado y la rúbrica | Propuesta de alcance, supuestos y contradicciones | Líder técnico |
| Especificar | Spec Kit 1.4.9 con el agente: constitución, spec, plan, modelo, contrato y tareas | Negocio (aclaraciones) y líder; checklist de calidad |
| Generar código | Agente de código guiado por [AGENTS.md](../../AGENTS.md) y el contrato de API; backend y frontend en paralelo | Compilación, pruebas y revisión en pull request |
| Generar pruebas | Pruebas escritas desde los criterios de aceptación de cada HT | QA y ejecución contra PostgreSQL real |
| Documentar | Plan, reglas, pruebas y guía de operación | Líder técnico |

**Lo que la IA no hace:** decidir reglas del trámite, aprobar requisitos, fusionar código ni ver
datos reales.

### 5.2 Validaciones que se conservan como reglas verificables del sistema

| Regla | Dónde se aplica | Prueba |
|---|---|---|
| Anexo obligatorio, formatos por contenido y tamaño | Servicio + `CHECK` en la base | `ValidadorAnexosTest`, `RadicacionIT` |
| El predio debe ser del ciudadano | Consulta por propietario | `RadicacionIT` |
| Acceso solo a lo propio; rol para la bandeja | Spring Security + consultas por dueño | `SeguridadIT`, `ConsultaSolicitudIT` |
| Transiciones permitidas y estados finales | Máquina de estados del dominio | `SolicitudTransicionesTest`, `RevisionSolicitudIT` |
| Fecha de revisión solo con la decisión; motivo al rechazar | Dominio + `CHECK` en la base | `SolicitudTransicionesTest`, `RevisionSolicitudIT` |
| Confirmación de pago duplicada | Candados + índice único parcial | `ConfirmacionPagoIT`, `RecorridoHttpIT` |
| Actuaciones inmutables | Trigger de PostgreSQL | `RevisionSolicitudIT` |

Las 16 reglas, con su requisito, su ubicación en el código y sus pruebas, están en [REGLAS.md](REGLAS.md).

### 5.3 Quién aprueba los cambios que afectan los requisitos del trámite

- **La persona de negocio** (en producción, la dependencia de la Alcaldía dueña del trámite)
  aprueba todo cambio de requisitos: documentos exigidos, estados, plazos o valores.
- **El líder técnico** aprueba el impacto técnico y que el cambio quede en la spec, en las HT y en
  las pruebas antes del código.
- **La IA puede proponer** cambios, pero nunca aprobarlos.
- El cambio entra por pull request a `spec.md` y queda en la sección Clarifications. Ejemplo real:
  la regla del pago se decidió, se revisó contra el enunciado y se corrigió; ambas decisiones
  quedaron registradas.

### 5.4 Evidencia: la IA se equivocó y las pruebas lo atraparon

Fallos **reales** del código generado durante la construcción, registrados en la
[bitácora de IA](BITACORA_IA.md):

| HT | Qué hizo mal el código generado | Qué lo atrapó | Corrección |
|---|---|---|---|
| HT-05 | `FirmaPasarela` con dos constructores: Spring no podía crear el componente y la aplicación no arrancaba. Las pruebas unitarias pasaban. | Todas las `*IT` (arranque de la aplicación) | Indicar a Spring el constructor (`@Autowired`) |
| HT-04 | `saveAndFlush()` sobre una solicitud ya cargada hacía *merge* e insertaba una actuación vacía. La base lo rechazó por `NOT NULL`. | 7 pruebas de `RevisionSolicitudIT` y 1 de `ConfirmacionPagoIT` (HTTP 500) | Usar `flush()` |
| HT-02 | El formato de pesos dependía de la versión de Node: pasaba en la máquina del agente y fallaba con el Node fijado del build. | `formato.test.ts` dentro de `./mvnw verify` | Fijar los decimales del formato |
| HT-01 | Las rutas de la SPA también capturaban `/assets/*.js` y `*.css`, y la página quedaba en blanco. | Revisión manual en el navegador; ninguna prueba cargaba la interfaz | Resolución de recursos estáticos y prueba de regresión `EntregaSpaIT` |

Las dos primeras pasaban las pruebas unitarias y solo las detectó la integración contra PostgreSQL
real; la tercera la detectó el build reproducible; la cuarta, la revisión humana. Por eso se exigen
las tres capas: pruebas de integración, build reproducible y revisión humana.

Además, el paso **`/speckit-analyze`** de Spec Kit comparó spec, plan y tareas contra la constitución
y encontró que el agente había omitido la compuerta de formato y análisis estático. Al conectarla,
detectó 40 archivos con formato distinto y un *cast* redundante. Ver el
[informe del análisis](../../specs/001-portal-tramites-mosquera/checklists/analisis.md).

---

## 6. Herramientas, datos y ambientes

| Herramienta | Función | Criterio de selección |
|---|---|---|
| **GitHub Copilot** (agente en VS Code) | Generar código, pruebas y documentos desde la spec | Integrado con GitHub; licencias por usuario con presupuestos y reportes de uso; modelos Claude y GPT |
| **Spec Kit 1.4.9** | Proceso guiado por especificaciones: constitución, spec, plan, tareas | Herramienta abierta de GitHub; artefactos en Markdown versionados; funciona con varios agentes |
| **Claude Code** (alternativa) | Mismo flujo con el mismo `AGENTS.md` | Mismas tarifas por token que el Desafío A |
| Spring Boot 4.1, React 19, PostgreSQL 17 | Prototipo | Ver sección 4.1 |
| JUnit 5, Testcontainers, MockMvc, Vitest | Pruebas | PostgreSQL real en las pruebas; reproducible en cualquier máquina con Docker |
| Docker Compose y GitHub Actions | Ejecución local y CI | Un comando para levantar y uno para probar |

**Qué puede enviarse a un servicio de IA y qué no**

| Puede ir a la IA | Se queda en ambientes autorizados |
|---|---|
| Código del repositorio, spec, contratos, datos ficticios (dominio `.test`) y salidas de las pruebas | Datos de ciudadanos, documentos de identidad, anexos reales, credenciales, secretos, bases y registros de producción |

**Controles:** plan Copilot Business con políticas de la organización y exclusión de contenido para
rutas sensibles; secretos solo en variables de entorno (Key Vault en Azure); `.gitignore` para
`.env`; datos de demo evidentemente ficticios. El portal no envía nada a la IA porque no la usa.

---

## 7. Costo de construir con IA

Tarifas de la documentación oficial de GitHub Copilot (por millón de tokens; 1 AI credit = USD
0,01), iguales a las de Anthropic usadas en el Desafío A:

| Modelo | Entrada | Entrada en caché | Salida |
|---|---|---|---|
| Claude Sonnet 5.5 (estándar) | USD 2 | USD 0,10 | USD 10 |
| Claude Opus 5.5 (alto) | USD 4 | USD 0,20 | USD 20 |

| Concepto | Supuesto | Modelo | USD |
|---|---|---|---|
| Especificación, plan y tareas | 3 M tokens de entrada + 0,3 M de salida | Sonnet 5.5 | 9,0 |
| Implementación de 7 HT | Por HT: 1,5 M de entrada + 60.000 de salida (mismo supuesto del Desafío A) | Sonnet 5.5 | 25,2 |
| Revisiones críticas (seguridad e idempotencia) | 2 × (0,5 M de entrada + 20.000 de salida) | Opus 5.5 | 4,8 |
| Contingencia 50 % | Reintentos y retrabajo | - | 19,5 |
| **Presupuesto** | Sin caché (escenario conservador) | | **≈ 58,5 · tope duro 90** |

- **Licencias:** 4 asientos Copilot Business (líder, senior, junior y QA) cuestan USD 76 al mes e
  incluyen 7.600 AI credits compartidos. El consumo estimado (≈ 5.850 créditos) cabe en ese fondo:
  el costo incremental esperado sobre las licencias es USD 0.
- **Medición:** reporte de uso de Copilot por usuario, modelo y día; cada sesión se registra por HT
  en la [bitácora](BITACORA_IA.md).
- **Costo real del prototipo: USD 19**, una licencia Copilot Business durante un mes. Con licencia
  por usuario el costo es fijo y mensual; el presupuesto por tokens queda como referencia y como
  base de los topes. El reporte no separa el consumo por HT; la mejora para el equipo es registrarlo
  al cerrar cada HT ([bitácora](BITACORA_IA.md)).
- **Alertas y topes:** presupuesto por usuario con corte duro (líder 30, senior 30, junior 20 y QA 10:
  USD 90) y alertas de la organización al 50 %, 80 % y 100 %.
- **Ante sobreconsumo:** revisar las sesiones más costosas; reducir el contexto (spec y tareas en lugar
  del repositorio completo); usar el modelo estándar para tareas simples; ampliar el tope solo con
  aprobación del líder técnico. Las sugerencias en línea de Copilot no consumen créditos.
- **Costo de operar IA en el portal: USD 0**, porque no tiene funciones de IA.

---

## 8. Calidad

### 8.1 Criterios de aceptación medibles

| Criterio | Umbral | Cómo se verifica |
|---|---|---|
| Radicados únicos | 0 repetidos, incluidas 10 radicaciones simultáneas | `RadicacionIT` |
| Rechazos de radicación | 0 solicitudes creadas sin anexo, con predio ajeno, con anexos inválidos o sin autorización | `RadicacionIT` |
| Acceso restringido | 100 % de accesos ajenos rechazados sin exponer datos | `SeguridadIT`, `ConsultaSolicitudIT` |
| Transiciones | 100 % de transiciones no permitidas rechazadas; 100 % de cambios con actuación | `RevisionSolicitudIT` |
| Pago duplicado | 10 entregas de la misma confirmación producen 1 pago y 1 actuación | `ConfirmacionPagoIT` |
| Reproducibilidad | Una persona ajena levanta y prueba el sistema en menos de 15 minutos solo con la guía | [OPERACION.md](OPERACION.md) |
| Trazabilidad | 100 % de reglas con requisito, HT y prueba | [REGLAS.md](REGLAS.md) |

Los 10 criterios de éxito completos están en la spec (SC-001 a SC-010).

### 8.2 Pruebas automatizadas

| Nivel | Cantidad | Qué cubre |
|---|---|---|
| Frontend | 36 | Validaciones del formulario, CSRF, rutas por rol y acciones del funcionario |
| Unitarias del backend | 30 | Máquina de estados, anexos, firma HMAC, radicado |
| Integración (PostgreSQL 17 real) | 48 | Recorridos, acceso restringido, concurrencia, idempotencia, atomicidad, inmutabilidad y entrega de la SPA |
| **Total** | **114** | `./mvnw verify` en unos 2 minutos |

El mismo comando aplica las **compuertas de calidad** de la constitución: formato del código Java (spring-javaformat), advertencias del compilador tratadas como error y lint del frontend (oxlint). Si una falla, el build falla.

`./mvnw verify` ejecuta todo con un solo comando, también en CI. Detalle en [PRUEBAS.md](PRUEBAS.md).

### 8.3 Revisión humana

- Pull request obligatorio para todo código generado; la IA no aprueba ni fusiona.
- El senior revisa al junior; el líder revisa al senior y todo cambio a reglas, seguridad o
  migraciones; QA verifica la evidencia de los criterios.
- Si una prueba se debilita o se borra, el pull request debe explicarlo y el líder debe aprobarlo
  (constitución, principio III).

---

## 9. Evidencias exigidas antes de autorizar el paso a producción

- [ ] 100 % de los criterios de aceptación críticos automatizados y en verde en CI.
- [ ] Cero hallazgos críticos o altos abiertos en análisis de seguridad (SAST, dependencias y pentest).
- [ ] Integraciones reales probadas: identidad, expediente (con reintentos) y pasarela en sandbox con firma.
- [ ] Conciliación de pagos de al menos un ciclo de piloto sin diferencias sin explicar.
- [ ] Prueba de carga con la concurrencia que defina la Alcaldía: p95 menor de 2 segundos.
- [ ] Respaldo y restauración de la base y de los anexos ensayados; plan de reversión de la versión.
- [ ] Antivirus de anexos, retención documental y política de tratamiento de datos aprobados.
- [ ] Monitoreo y alertas activos; guía de operación probada por alguien ajeno al equipo.
- [ ] Simulador de pasarela y datos de demostración desactivados.
- [ ] UAT firmada por la persona de negocio y go/no-go del líder técnico.

---

## 10. Documentación: dónde queda

Todo queda versionado en Git junto al código:

```
Retos/
 ├── AGENTS.md                         instrucciones permanentes del agente de código
 ├── .specify/memory/constitution.md   principios que gobiernan el proyecto
 ├── specs/001-portal-tramites-mosquera/
 │    ├── spec.md                      requisitos, reglas, casos de borde, criterios, supuestos
 │    ├── plan.md                      plan técnico y presupuesto de IA
 │    ├── research.md                  decisiones técnicas (ADR)
 │    ├── data-model.md                modelo de datos, estados y restricciones
 │    ├── contracts/api.md             interfaces: API REST y webhook de pagos
 │    ├── quickstart.md                validación rápida de los escenarios
 │    └── tasks.md                     7 HT con DoR, criterios de aceptación y DoD
 └── Desafio-B/
      ├── docs/PLAN_DESAFIO_B.md       este plan
      ├── docs/REGLAS.md               reglas → requisito → código → prueba
      ├── docs/PRUEBAS.md              tipos de prueba, cómo ejecutarlas y qué cubren
      ├── docs/OPERACION.md            guía de operación y guion de la demo
      ├── docs/BITACORA_IA.md          uso de IA, consumo y errores atrapados
      ├── docs/diagramas/              fuentes .mmd e imágenes
      ├── docs/evidencias/             capturas del recorrido revisado en el navegador
      ├── backend/                     Spring Boot, scripts SQL (Flyway) y pruebas
      └── frontend/                    React y sus pruebas
```

---

## 11. Riesgos e incertidumbres

| Riesgo | Mitigación |
|---|---|
| Los requisitos reales del trámite (documentos, valores, tiempos) difieren de los supuestos | Se marcan como supuestos en la spec; el negocio los valida en la fase 3 |
| La IA genera código que compila pero viola una regla | Pruebas desde los criterios contra PostgreSQL real; revisión humana (sección 5.4) |
| La integración con el sistema documental no tiene API | Patrón outbox con adaptador; si solo hay intercambio de archivos, lotes con conciliación |
| Pagos perdidos o duplicados en producción | Webhook idempotente + conciliación diaria + revisión humana de novedades |
| Picos de radicación al cierre de plazos | Prueba de carga antes de producción; escalado horizontal en Container Apps |
| Supuestos de costo de IA inexactos | Medición por HT en la bitácora y recalibración después de la fase 1 |
