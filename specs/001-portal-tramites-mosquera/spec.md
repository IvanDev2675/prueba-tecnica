# Especificación de funcionalidad: Portal de trámites de Mosquera

**Directorio de la funcionalidad**: `specs/001-portal-tramites-mosquera`

**Creada**: 2026-12-08

**Estado**: Aprobada por negocio y líder técnico (2026-12-08); implementada

**Entrada**: Enunciado del Desafío B de la prueba técnica de Sysman S.A.S.: "Una alcaldía quiere
ofrecer un portal (supongamos la Alcaldía de Mosquera) donde el ciudadano pueda radicar una
solicitud de permiso relacionada con la modificación de su predio, para dejarla en un estado de
Radicada; luego simula que un empleado de la alcaldía la revisa y la da por aprobada actualizando
la fecha de revisión." Recorrido mínimo exigido: el ciudadano se identifica, selecciona o indica su
predio, diligencia el formulario, adjunta al menos un soporte y envía la solicitud; el portal genera
un radicado y permite consultar el estado; un funcionario puede ver la solicitud y cambiarla a En
revisión. La rúbrica exige además casos verificables de acceso restringido y de confirmación de pago
duplicada.

## Clarifications

### Session 2026-12-08

Decisiones de la persona de negocio (en este ejercicio, el líder técnico asumió ese rol):

- Q: ¿El prototipo incluye que el funcionario rechace o devuelva una solicitud? → A: Sí, rechazo
  desde En revisión con motivo obligatorio. La devolución para corrección queda fuera.
- Q: ¿Cuándo se registra la fecha de revisión? → A: Cuando el funcionario emite la decisión
  (aprobar o rechazar). El paso a En revisión queda con su fecha en el historial.
- Q: ¿El pago confirmado es requisito para aprobar? → A: Sí. El funcionario ve el estado del pago y
  solo puede aprobar si la liquidación está Pagada. Pasar a En revisión y rechazar no exigen pago.
- Revisión de conformidad con el enunciado (2026-12-08, líder técnico): se revierte la respuesta
  anterior. El enunciado describe la aprobación sin condición de pago, y exigirlo agrega una regla
  ajena al reto. Decisión vigente: el pago se verifica y se muestra al ciudadano y al funcionario,
  pero no bloquea la aprobación ni el rechazo (FR-020).

## Escenarios de usuario y pruebas *(obligatorio)*

Las historias están ordenadas por prioridad de construcción. Todas son necesarias para la
demostración; cada una puede probarse de forma independiente con los datos de demostración.

### Historia de usuario 1 - Radicar una solicitud sobre un predio propio (Prioridad: P1)

Un ciudadano ingresa al portal con su cuenta, selecciona uno de sus predios o indica su número
predial, diligencia el formulario, adjunta al menos un soporte, autoriza el tratamiento de sus datos
y envía. El portal registra la solicitud en estado Radicada, le asigna un radicado único y se lo
muestra.

**Por qué esta prioridad**: es el recorrido central del enunciado; sin radicación no existe trámite.

**Prueba independiente**: con una cuenta de ciudadano de demostración, radicar sobre un predio
propio con un PDF válido y verificar el radicado, el estado Radicada y la actuación de radicación.

**Escenarios de aceptación**:

1. **Dado** un ciudadano identificado con predios asociados, **cuando** selecciona uno de sus
   predios, diligencia los campos obligatorios, adjunta un PDF válido, autoriza el tratamiento de
   datos y envía, **entonces** se crea una solicitud en estado Radicada, se muestra un radicado único
   con formato `MOS-AAAA-NNNNNN` y queda una actuación de radicación con fecha y hora.
2. **Dado** un ciudadano identificado, **cuando** escribe el número predial de uno de sus predios en
   lugar de seleccionarlo, **entonces** el sistema lo reconoce y la radicación continúa igual que en
   el escenario 1.
3. **Dado** un ciudadano identificado, **cuando** indica un número predial que no existe o que no
   está asociado a su cuenta, **entonces** no se crea la solicitud y se muestra el mismo mensaje en
   ambos casos ("El predio indicado no está asociado a su cuenta"), sin revelar datos de otros
   propietarios.
4. **Dado** un formulario completo, **cuando** el ciudadano envía sin anexos, **entonces** no se crea
   la solicitud ni se consume un radicado y se indica que se requiere al menos un soporte.
5. **Dado** un formulario completo, **cuando** adjunta un archivo de tipo no permitido, un archivo
   cuyo contenido no corresponde a su extensión, un archivo vacío o un archivo mayor de 5 MB,
   **entonces** la solicitud no se crea y se indica cuál archivo se rechazó y por qué.
6. **Dado** un formulario completo, **cuando** el ciudadano no autoriza el tratamiento de datos,
   **entonces** la solicitud no se crea.
7. **Dado** un envío ya procesado, **cuando** el mismo envío se repite por doble clic o reintento de
   red, **entonces** existe una sola solicitud y ambas respuestas muestran el mismo radicado.
8. **Dado** un visitante sin sesión, **cuando** intenta abrir el formulario de radicación,
   **entonces** el sistema le pide identificarse.
9. **Dado** un funcionario identificado, **cuando** intenta radicar, **entonces** la operación se
   niega porque solo los ciudadanos radican.

---

### Historia de usuario 2 - Consultar el estado y el historial de mis solicitudes (Prioridad: P2)

El ciudadano ve la lista de sus solicitudes y abre el detalle de cada una: datos diligenciados,
anexos, estado actual, fecha de revisión cuando exista, estado del pago e historial de actuaciones.
Solo puede ver lo propio.

**Por qué esta prioridad**: el enunciado exige consultar el estado, y aquí se demuestra el acceso
restringido entre ciudadanos.

**Prueba independiente**: con dos cuentas de ciudadano, verificar que cada una ve solo sus
solicitudes y que el intento de abrir una solicitud ajena no muestra ningún dato.

**Escenarios de aceptación**:

1. **Dado** un ciudadano con solicitudes, **cuando** abre "Mis solicitudes", **entonces** ve solo sus
   solicitudes, de la más reciente a la más antigua, con radicado, predio, tipo de modificación,
   estado y fecha de radicación.
2. **Dado** una solicitud propia, **cuando** abre su detalle o la busca por radicado, **entonces** ve
   los datos diligenciados, sus anexos descargables, el estado actual, la fecha de revisión si
   existe, el estado del pago y el historial cronológico de actuaciones.
3. **Dado** una solicitud de otro ciudadano, **cuando** intenta abrirla por radicado o por enlace
   directo, o descargar uno de sus anexos, **entonces** el sistema responde igual que ante un radicado
   inexistente y no muestra ningún dato de esa solicitud.
4. **Dado** que un funcionario cambió el estado de una solicitud, **cuando** el ciudadano la consulta
   de nuevo, **entonces** ve el estado actualizado y la nueva actuación.

---

### Historia de usuario 3 - Revisar, aprobar o rechazar una solicitud (Prioridad: P3)

Un funcionario de la Alcaldía ve la bandeja de solicitudes, filtra por estado, abre el detalle con
sus anexos y el estado del pago, la pasa a En revisión y después la aprueba o la rechaza con un
motivo. Cada cambio deja una actuación con el funcionario, la fecha y hora y la observación o el
motivo.

**Por qué esta prioridad**: completa el recorrido del funcionario exigido por el enunciado y
demuestra las reglas de transición de estados y el acceso restringido por rol.

**Prueba independiente**: con dos solicitudes Radicadas, un funcionario las pasa a En revisión;
aprueba una y rechaza la otra con motivo; se verifican estados, fechas y actuaciones.

**Escenarios de aceptación**:

1. **Dado** un funcionario identificado, **cuando** abre la bandeja, **entonces** ve las solicitudes
   de todos los ciudadanos, de la más antigua a la más reciente, con radicado, solicitante, predio,
   tipo de modificación, estado, estado del pago y fecha de radicación, y puede filtrar por estado.
2. **Dado** una solicitud en la bandeja, **cuando** el funcionario abre el detalle, **entonces** ve
   los datos del solicitante y del predio, el formulario, los anexos descargables, el estado del
   pago y el historial de actuaciones.
3. **Dado** una solicitud Radicada, **cuando** el funcionario la pasa a En revisión, **entonces** su
   estado cambia a En revisión y queda una actuación con el funcionario y la fecha y hora.
4. **Dado** una solicitud En revisión, **cuando** el funcionario la aprueba, **entonces** su estado
   cambia a Aprobada, se registra la fecha de revisión y queda una actuación, sin importar si el pago
   está Pendiente o Pagado.
5. **Dado** una solicitud En revisión, **cuando** el funcionario abre el detalle, **entonces** ve si
   la liquidación está Pendiente o Pagada y, si está Pagada, la fecha y el identificador de la
   transacción verificada.
6. **Dado** una solicitud En revisión, **cuando** el funcionario la rechaza con un motivo,
   **entonces** su estado cambia a Rechazada, se registra la fecha de revisión y queda una actuación
   con el motivo, que el ciudadano puede ver.
7. **Dado** una solicitud En revisión, **cuando** el funcionario intenta rechazarla sin motivo,
   **entonces** la operación se rechaza y el estado no cambia.
8. **Dado** una solicitud Radicada, **cuando** el funcionario intenta aprobarla o rechazarla
   directamente, **entonces** la operación se rechaza, el estado no cambia y no se crea ninguna
   actuación.
9. **Dado** una solicitud Aprobada o Rechazada, **cuando** se intenta cualquier cambio de estado,
   **entonces** se rechaza porque ambos son estados finales.
10. **Dado** dos funcionarios con la misma solicitud abierta, **cuando** ambos intentan cambiarla
    casi al mismo tiempo, **entonces** solo se aplica un cambio y el otro funcionario recibe un aviso
    de que la solicitud cambió.
11. **Dado** un ciudadano identificado, **cuando** intenta abrir la bandeja o cambiar el estado de
    una solicitud, incluso escribiendo la dirección directamente, **entonces** se niega la operación
    y nada cambia.

---

### Historia de usuario 4 - Pagar el trámite y registrar la confirmación sin duplicados (Prioridad: P4)

Al radicar, el portal genera una liquidación con un valor ficticio y una referencia de pago única.
El ciudadano paga en una pasarela simulada y la pasarela notifica la confirmación al portal. El
portal registra el pago una sola vez aunque la confirmación llegue repetida. El ciudadano y el
funcionario ven el estado del pago verificado.

**Por qué esta prioridad**: el enunciado pide registrar y conciliar la confirmación del pago, y la
rúbrica exige un caso verificable de confirmación duplicada.

**Prueba independiente**: enviar la misma confirmación de pago varias veces, incluso de forma
simultánea, y verificar que existe un solo pago y una sola actuación de pago.

**Escenarios de aceptación**:

1. **Dado** una solicitud radicada, **cuando** el ciudadano la consulta, **entonces** ve una
   liquidación Pendiente con su referencia de pago y su valor.
2. **Dado** una liquidación Pendiente, **cuando** el ciudadano completa el pago en la pasarela
   simulada, **entonces** la pasarela notifica la confirmación, la liquidación queda Pagada con fecha,
   valor e identificador de transacción, y queda una actuación de pago confirmado.
3. **Dado** una confirmación ya registrada, **cuando** llega de nuevo la misma confirmación,
   **entonces** no se crea un segundo pago ni una segunda actuación, la pasarela recibe una respuesta
   de éxito y la recepción repetida queda registrada para auditoría.
4. **Dado** una liquidación Pendiente, **cuando** la misma confirmación llega 10 veces de forma
   simultánea, **entonces** existe exactamente un pago registrado.
5. **Dado** una confirmación registrada, **cuando** llega otra con el mismo identificador de
   transacción pero con distinto valor o referencia, **entonces** se rechaza, no modifica el pago y
   queda registrada como novedad para conciliación.
6. **Dado** el portal en funcionamiento, **cuando** llega una confirmación que no está autenticada
   como proveniente de la pasarela, **entonces** se rechaza y nada cambia.
7. **Dado** el portal en funcionamiento, **cuando** llega una confirmación para una referencia
   inexistente o con un valor distinto al liquidado, **entonces** la liquidación no cambia y la
   confirmación queda registrada como novedad para conciliación.
8. **Dado** una liquidación Pagada, **cuando** llega la confirmación de una transacción distinta
   para la misma referencia, **entonces** la liquidación sigue pagada una sola vez y la segunda
   transacción queda como novedad para conciliación, por ejemplo para una devolución.
9. **Dado** un ciudadano identificado, **cuando** intenta marcar un pago como confirmado por su
   cuenta, **entonces** la operación se niega; solo la pasarela confirma pagos.
10. **Dado** una solicitud Rechazada con liquidación Pendiente, **cuando** el ciudadano la consulta,
    **entonces** no se le ofrece pagar, y una confirmación que llegue después se registra como novedad
    para conciliación sin marcar la liquidación como Pagada.

---

### Casos de borde

- La sesión expira mientras el ciudadano diligencia el formulario: se le pide identificarse de nuevo
  y no queda ninguna solicitud parcial.
- Falla el almacenamiento de un anexo a mitad de la radicación: no queda solicitud, radicado ni
  anexo huérfano; el ciudadano puede reintentar.
- Se envían más de 5 anexos o el total supera 25 MB: la solicitud no se crea.
- Un anexo tiene un nombre con caracteres especiales o rutas como `../`: se guarda con un nombre
  interno seguro y se muestra el nombre original saneado.
- La descripción incluye código HTML o de script: se guarda y se muestra como texto, nunca se
  ejecuta.
- Un ciudadano no tiene predios asociados: ve un mensaje explicativo y no puede radicar.
- Un predio tiene otra solicitud en curso: se permite radicar una nueva.
- Varias radicaciones ocurren al mismo tiempo: ningún radicado se repite.
- Una radicación falla después de reservar un consecutivo: puede quedar un salto en la numeración,
  pero nunca un radicado repetido.
- Un funcionario intenta cambiar una solicitud inexistente: el sistema indica que no existe.
- Se intenta descargar un anexo sin sesión: se niega.
- La pasarela notifica un pago rechazado: se registra y la liquidación sigue Pendiente; el ciudadano
  puede intentar de nuevo.
- Una solicitud con pago confirmado se rechaza: el pago se conserva y la devolución del dinero queda
  fuera del prototipo.
- Las fechas se muestran en hora de Colombia aunque el servidor use otra zona horaria.

## Requisitos *(obligatorio)*

### Requisitos funcionales

**Identificación y acceso**

- **FR-001**: El sistema MUST permitir que ciudadanos y funcionarios se identifiquen con cuentas de
  demostración (correo y contraseña) y MUST distinguir ambos roles.
- **FR-002**: Todas las funciones, salvo la identificación, MUST requerir una sesión activa. La
  sesión MUST expirar tras 30 minutos de inactividad.
- **FR-003**: El sistema MUST determinar la identidad y el rol únicamente a partir de la sesión,
  nunca a partir de identificadores, roles o estados enviados por el navegador.
- **FR-004**: Un ciudadano MUST acceder únicamente a sus propias solicitudes, anexos y
  liquidaciones; ante un recurso ajeno, el sistema MUST responder igual que ante uno inexistente.
- **FR-005**: Solo los ciudadanos MUST poder radicar; solo los funcionarios MUST poder ver la
  bandeja y cambiar estados.

**Predios**

- **FR-006**: El ciudadano MUST ver la lista de predios asociados a su cuenta, con número predial y
  dirección, y MUST poder seleccionar uno.
- **FR-007**: El ciudadano MUST poder indicar un número predial manualmente; el sistema MUST
  aceptarlo solo si existe y está asociado a ese ciudadano, y MUST usar el mismo mensaje cuando no
  existe y cuando pertenece a otra persona.

**Radicación**

- **FR-008**: El formulario MUST pedir: predio; tipo de modificación, de un catálogo (Ampliación,
  Remodelación, Cerramiento, Demolición parcial, Reforzamiento estructural); descripción de la obra,
  de 20 a 1.000 caracteres; área a intervenir en metros cuadrados, mayor que 0 y hasta 10.000, con
  máximo dos decimales; y autorización de tratamiento de datos personales.
- **FR-009**: La radicación MUST exigir entre 1 y 5 anexos en formato PDF, JPG o PNG, verificados
  por su contenido y no solo por su extensión; cada anexo MUST tener entre 1 byte y 5 MB, y el total
  MUST ser de máximo 25 MB.
- **FR-010**: La radicación MUST ser una operación completa o nula: crear la solicitud en estado
  Radicada, asignar el radicado, guardar los anexos, registrar la actuación de radicación y generar
  la liquidación. Si algún paso falla, no se guarda nada.
- **FR-011**: El radicado MUST tener el formato `MOS-AAAA-NNNNNN`, donde AAAA es el año de
  radicación y NNNNNN un consecutivo; MUST ser único y nunca reutilizarse.
- **FR-012**: Repetir el mismo envío del formulario MUST NOT crear una segunda solicitud; MUST
  devolver el radicado de la solicitud ya creada.
- **FR-013**: Los errores de validación MUST indicarse junto a cada campo y conservar los datos
  diligenciados.

**Consulta del ciudadano**

- **FR-014**: El ciudadano MUST poder ver la lista de sus solicitudes y el detalle de cada una:
  datos diligenciados, anexos, estado actual, fecha de revisión si existe, estado del pago e
  historial de actuaciones.
- **FR-015**: El ciudadano MUST poder buscar una de sus solicitudes por radicado.

**Gestión del funcionario**

- **FR-016**: El funcionario MUST ver una bandeja con las solicitudes de todos los ciudadanos, de la
  más antigua a la más reciente, filtrable por estado y con el estado del pago visible.
- **FR-017**: El funcionario MUST poder abrir el detalle de cualquier solicitud y descargar sus
  anexos.
- **FR-018**: Las únicas transiciones permitidas MUST ser Radicada → En revisión, En revisión →
  Aprobada y En revisión → Rechazada. Aprobada y Rechazada son estados finales. Cualquier otra
  transición MUST rechazarse sin cambios.
- **FR-019**: La fecha de revisión MUST registrarse cuando el funcionario emite la decisión (aprobar
  o rechazar) y MUST permanecer vacía antes de la decisión. El paso a En revisión queda con su fecha
  en el historial de actuaciones.
- **FR-020**: La decisión de aprobar o rechazar MUST NOT depender del estado del pago; el
  funcionario MUST ver el estado verificado de la liquidación al decidir.
- **FR-021**: Rechazar MUST exigir un motivo de 10 a 500 caracteres, visible para el ciudadano. Los
  demás cambios de estado MUST admitir una observación opcional de hasta 500 caracteres.
- **FR-022**: Un cambio de estado MUST aplicarse solo si la solicitud sigue en el estado que el
  funcionario estaba viendo; si cambió, MUST rechazarse con un aviso.

**Registro de actuaciones**

- **FR-023**: Cada radicación, cambio de estado y pago confirmado MUST crear una actuación con fecha
  y hora, actor (rol e identificador), acción, estado anterior, estado nuevo y observación o motivo.
  Las actuaciones MUST NOT poder editarse ni eliminarse.
- **FR-024**: El ciudadano MUST ver la acción, la fecha, los estados y la observación o el motivo de
  cada actuación de sus solicitudes; el funcionario MUST ver además quién la realizó.

**Liquidación y pago**

- **FR-025**: Al radicar, el sistema MUST generar una liquidación en pesos colombianos con un valor
  fijo ficticio y una referencia de pago única, en estado Pendiente.
- **FR-026**: El ciudadano MUST poder iniciar el pago en una pasarela simulada mientras la solicitud
  no esté Rechazada; la pasarela MUST notificar la confirmación al portal de forma independiente al
  navegador del ciudadano.
- **FR-027**: El portal MUST aceptar confirmaciones solo si están autenticadas como provenientes de
  la pasarela.
- **FR-028**: Una confirmación, identificada por el identificador de transacción de la pasarela,
  MUST aplicarse como máximo una vez, aunque llegue repetida o de forma simultánea. Las recepciones
  repetidas MUST responder con el mismo resultado y quedar registradas para auditoría.
- **FR-029**: Las confirmaciones inconsistentes (referencia inexistente, valor distinto al
  liquidado, mismo identificador de transacción con datos distintos, segunda transacción para una
  liquidación ya pagada o pago de una solicitud Rechazada) MUST NOT modificar la liquidación y MUST
  registrarse como novedades para conciliación.
- **FR-030**: El ciudadano y el funcionario MUST ver el estado de la liquidación en el detalle de la
  solicitud.

**Datos de demostración**

- **FR-031**: El sistema MUST incluir datos de demostración evidentemente ficticios: al menos dos
  ciudadanos con predios distintos, uno de ellos con más de un predio, y al menos un funcionario.
- **FR-032**: El portal MUST mostrar de forma visible que es un ambiente de demostración con datos
  ficticios.

### Requisitos no funcionales

- **NFR-001 Seguridad**: las contraseñas nunca se almacenan en texto claro; los mensajes de error no
  exponen detalles internos; los anexos solo se entregan a usuarios autorizados; el contenido escrito
  por usuarios se muestra siempre como texto.
- **NFR-002 Privacidad**: se recogen solo los datos necesarios para el trámite; los registros
  operativos no contienen contenido de anexos ni datos personales completos; la autorización de
  tratamiento de datos queda registrada con su fecha.
- **NFR-003 Auditoría**: el 100 % de las radicaciones, cambios de estado y pagos confirmados tienen
  actuación con actor y fecha.
- **NFR-004 Reproducibilidad**: el prototipo se levanta desde cero, con sus datos de demostración,
  siguiendo una guía documentada; la suite de pruebas completa se ejecuta con un solo comando.
- **NFR-005 Usabilidad y accesibilidad**: interfaz en español; formularios con etiquetas, navegables
  con teclado y con mensajes de error asociados a cada campo; uso cómodo desde 360 píxeles de ancho.
- **NFR-006 Compatibilidad**: funciona en las dos últimas versiones de Chrome, Edge y Firefox.
- **NFR-007 Portabilidad**: la configuración por ambiente (credenciales, rutas de almacenamiento,
  valores de la liquidación) se cambia sin modificar el código, para permitir un despliegue futuro
  en nube.
- **NFR-008 Desempeño para producción**: antes de producción, el 95 % de las consultas y cambios de
  estado deben completarse en menos de 2 segundos con la concurrencia que defina la Alcaldía. En el
  prototipo es un objetivo de referencia, no una evidencia exigida.

### Información intercambiada con la Alcaldía

| Origen → destino | Información | Momento |
|---|---|---|
| Portal → expediente de la Alcaldía | Radicado, fecha, solicitante, predio, tipo de modificación, descripción, área, anexos con su huella de integridad y autorización de datos | Al radicar |
| Expediente de la Alcaldía → portal | Número de expediente, cambios de estado, fecha de revisión y observaciones | Durante la revisión |
| Catastro → portal | Predios y sus propietarios | Consulta o sincronización |
| Pasarela de pagos → portal | Referencia, identificador de transacción, valor, fecha y resultado | Al pagar |
| Portal → tesorería de la Alcaldía | Pagos confirmados y novedades para conciliación | Corte diario |

En el prototipo, el expediente es el propio registro de la solicitud con sus actuaciones y anexos;
el catastro son los predios de demostración y la pasarela es un simulador.

### Entidades clave

- **Ciudadano**: persona que radica y consulta solicitudes; nombre y correo de demostración.
- **Funcionario**: empleado de la Alcaldía que revisa y aprueba solicitudes.
- **Predio**: inmueble ficticio con número predial y dirección; asociado a uno o más ciudadanos
  propietarios.
- **Tipo de modificación**: catálogo de tipos de obra que admite el trámite.
- **Solicitud**: trámite radicado por un ciudadano sobre un predio; tiene radicado, datos del
  formulario, estado (Radicada, En revisión, Aprobada o Rechazada), fecha de radicación y fecha de
  revisión.
- **Anexo**: soporte adjunto a una solicitud; tiene nombre original, tipo, tamaño y huella de
  integridad.
- **Actuación**: registro inmutable de cada acción sobre una solicitud.
- **Liquidación**: valor a pagar por una solicitud, con referencia de pago única y estado.
- **Confirmación de pago**: notificación de la pasarela con identificador de transacción, valor,
  fecha y resultado; cada recepción queda registrada.
- **Novedad de conciliación**: confirmación que no pudo aplicarse y requiere revisión humana.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: Un ciudadano de prueba completa la radicación, desde la identificación hasta ver su
  radicado, en menos de 5 minutos en su primer intento y sin ayuda.
- **SC-002**: 100 % de las radicaciones válidas obtienen un radicado único; 0 radicados repetidos en
  100 radicaciones de prueba, incluidas 10 simultáneas.
- **SC-003**: 0 solicitudes se crean sin anexo, con predio ajeno, con anexos inválidos o sin
  autorización de datos en los casos de rechazo probados.
- **SC-004**: 100 % de los intentos de ver, descargar o modificar recursos ajenos, y de los intentos
  de ciudadanos de cambiar estados, se rechazan sin exponer datos.
- **SC-005**: 100 % de las transiciones no permitidas se rechazan, incluido el rechazo sin motivo,
  y 100 % de los cambios de estado quedan con actuación, actor y fecha.
- **SC-006**: Una misma confirmación de pago recibida 10 veces, incluidas entregas simultáneas,
  produce exactamente 1 pago y 1 actuación de pago.
- **SC-007**: Tras la acción de un funcionario, el ciudadano ve el nuevo estado en su siguiente
  consulta, sin intervención manual.
- **SC-008**: Una persona ajena al equipo levanta el prototipo desde cero y ejecuta la suite completa
  siguiendo solo la guía, en menos de 15 minutos con las herramientas indicadas.

### Criterios del proceso de construcción

- **SC-009**: 100 % de los requisitos funcionales se pueden rastrear hasta una HT y al menos una
  prueba; 100 % de las reglas del trámite tienen prueba del caso válido y del caso rechazado.
- **SC-010**: El costo de construir con IA se reporta por HT, separado del costo de operar el
  portal, que es USD 0 en IA.

## Alcance

**Dentro del prototipo**

- Recorrido del ciudadano: identificación de demostración, predios, formulario, anexos, radicado y
  consulta de estado e historial.
- Recorrido del funcionario: bandeja, detalle con anexos y estado del pago, En revisión, Aprobada
  y Rechazada con motivo.
- Registro de actuaciones.
- Liquidación, pasarela simulada y confirmación de pago sin duplicados.
- Acceso restringido por rol y por propietario.
- Datos de demostración ficticios.

**Fuera del prototipo** (se describen en el plan cuando aplica)

- Integración real con identidad digital, catastro, gestión documental o expediente, y pasarela de
  pagos.
- Autorregistro de ciudadanos y recuperación de contraseña.
- Devolución de solicitudes para corrección y devolución de dinero de pagos.
- Notificaciones por correo o SMS.
- Proceso de conciliación diaria y su pantalla de gestión; el prototipo solo registra las novedades.
- Firma electrónica, análisis antivirus de anexos y tarifas reales.
- Reportes, estadísticas y aplicación móvil nativa.
- Funciones de IA dentro del portal.
- Despliegue en nube; el prototipo se ejecuta localmente y su diseño es compatible con Azure.

## Supuestos

- El trámite, el catálogo de tipos de modificación, los requisitos de anexos y el valor de la
  liquidación son ficticios y deben ser validados por la Alcaldía antes de producción.
- La identificación es simulada con cuentas de demostración. En producción se integraría con el
  proveedor de identidad que defina la Alcaldía.
- Los predios de demostración representan una copia ficticia del catastro; cualquier propietario
  asociado a un predio puede radicar sobre él, y cada solicitud solo es visible para quien la radicó.
- El radicado lo genera el portal. En producción podría asignarlo el sistema de gestión documental
  de la Alcaldía.
- Todos los funcionarios ven todas las solicitudes; no hay asignación por funcionario.
- Un predio puede tener varias solicitudes en curso al mismo tiempo.
- La liquidación tiene un valor fijo en pesos colombianos, sin impuestos ni descuentos.
- La pasarela identifica cada transacción con un identificador único.
- Contradicción del enunciado sobre estados: el recorrido mínimo pide cambiar a En revisión y la
  descripción pide aprobar actualizando la fecha de revisión. Se adoptan los estados Radicada →
  En revisión → Aprobada o Rechazada; la fecha de revisión se registra con la decisión (FR-019).
- Contradicción del enunciado sobre el pago: la rúbrica exige la confirmación duplicada, pero el
  recorrido mínimo no incluye el pago. El pago se modela como liquidación de la solicitud, se verifica
  y se muestra, pero no condiciona la decisión del funcionario (FR-020).
- Las normas de protección de datos personales y de accesibilidad aplicables a entidades públicas
  colombianas se verifican antes de producción; el prototipo aplica sus principios básicos.
