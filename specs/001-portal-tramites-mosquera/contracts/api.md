# Contrato de la API

Base: mismo origen que la SPA, prefijo `/api`. JSON en UTF-8. Fechas en ISO-8601 UTC
(`2026-12-08T20:04:05.123Z`); la interfaz las muestra en hora de Colombia. Dinero como número
decimal (`125000.00`, COP).

## Convenciones

- **Sesión**: cookie `JSESSIONID` (`HttpOnly`). El cliente envía `credentials: 'include'`.
- **CSRF**: toda petición que no sea GET (excepto el webhook) lleva el encabezado `X-XSRF-TOKEN`
  con el valor de la cookie `XSRF-TOKEN`. La cookie se emite al llamar `GET /api/auth/sesion`.
- **Errores** (`application/problem+json`, RFC 9457):

```json
{
  "type": "about:blank",
  "title": "Datos inválidos",
  "status": 400,
  "detail": "La solicitud tiene datos inválidos.",
  "errores": [{ "campo": "anexos[1]", "mensaje": "planos.exe: tipo no permitido. Use PDF, JPG o PNG." }]
}
```

| Código | Uso |
|---|---|
| 400 | Validación de campos o anexos (`errores` por campo) |
| 401 | Sin sesión, credenciales inválidas o firma de pasarela inválida |
| 403 | Rol sin permiso (ciudadano en la bandeja, funcionario radicando) |
| 404 | Recurso inexistente **o ajeno** (misma respuesta en ambos casos) |
| 409 | Transición no permitida o la solicitud cambió de estado |
| 413 | La petición supera el tamaño máximo |

## Valores enumerados

| Tipo | Valores |
|---|---|
| `Rol` | `CIUDADANO`, `FUNCIONARIO` |
| `EstadoSolicitud` | `RADICADA`, `EN_REVISION`, `APROBADA`, `RECHAZADA` |
| `AccionTransicion` | `INICIAR_REVISION`, `APROBAR`, `RECHAZAR` |
| `AccionActuacion` | `RADICACION`, `INICIO_REVISION`, `APROBACION`, `RECHAZO`, `PAGO_CONFIRMADO` |
| `ActorRol` | `CIUDADANO`, `FUNCIONARIO`, `PASARELA` |
| `EstadoLiquidacion` | `PENDIENTE`, `PAGADA` |
| `ResultadoPasarela` | `APROBADA`, `RECHAZADA` |
| `ResultadoConfirmacion` | `APLICADA`, `DUPLICADA`, `NOVEDAD`, `RECHAZO_REGISTRADO` |

## Autenticación

### `GET /api/auth/sesion` (público)
Emite la cookie CSRF. Respuesta 200:
```json
{ "autenticado": true, "usuario": { "nombre": "Ana Demo", "correo": "ana.demo@demo.mosquera.test", "rol": "CIUDADANO" } }
```
Sin sesión: `{ "autenticado": false, "usuario": null }`.

### `POST /api/auth/login` (público, con CSRF)
Petición: `{ "correo": "ana.demo@demo.mosquera.test", "contrasena": "Demo2026*" }`.
200 con el mismo cuerpo de `GET /api/auth/sesion`; 401 `Credenciales inválidas`.

### `POST /api/auth/logout`
204. Invalida la sesión.

## Catálogos y predios

### `GET /api/tipos-modificacion` (autenticado)
```json
[{ "codigo": "AMPLIACION", "nombre": "Ampliación" }]
```

### `GET /api/predios` (CIUDADANO)
Predios del ciudadano autenticado:
```json
[{ "numeroPredial": "MOSQ-DEMO-0001", "direccion": "Calle Ficticia 1 # 2-3, Mosquera (demo)" }]
```

## Radicación y consulta del ciudadano (CIUDADANO)

### `POST /api/solicitudes` (multipart/form-data)
Partes:
- `datos` (`application/json`):
```json
{
  "claveIdempotencia": "6f1c1c1e-6a7b-4a5e-9a51-6c3b6b1f2d11",
  "numeroPredial": "MOSQ-DEMO-0001",
  "tipoModificacion": "AMPLIACION",
  "descripcion": "Ampliación de una habitación en el segundo piso.",
  "areaM2": 18.5,
  "autorizaTratamientoDatos": true
}
```
- `anexos`: de 1 a 5 archivos PDF, JPG o PNG de máximo 5 MB cada uno.

Respuestas:
- 201 (nueva) o 200 (reenvío con la misma `claveIdempotencia`), encabezado `Location`:
```json
{ "radicado": "MOS-2026-000001", "estado": "RADICADA", "fechaRadicacion": "2026-12-08T20:04:05.123Z" }
```
- 400 con `errores` por campo. Mensajes clave:
  - `anexos`: `Debe adjuntar al menos un soporte.` / `Puede adjuntar máximo 5 soportes.`
  - `anexos[i]`: tipo no permitido, contenido que no corresponde, archivo vacío o mayor de 5 MB.
  - `numeroPredial`: `El predio indicado no está asociado a su cuenta.` (igual si no existe).
  - `autorizaTratamientoDatos`: `Debe autorizar el tratamiento de datos personales.`
- 403 si quien radica es funcionario.

### `GET /api/solicitudes?radicado=` (lista propia)
Ordenada de la más reciente a la más antigua; `radicado` es un filtro opcional exacto.
```json
[{
  "radicado": "MOS-2026-000001",
  "numeroPredial": "MOSQ-DEMO-0001",
  "direccionPredio": "Calle Ficticia 1 # 2-3, Mosquera (demo)",
  "tipoModificacion": "Ampliación",
  "estado": "RADICADA",
  "estadoPago": "PENDIENTE",
  "fechaRadicacion": "2026-12-08T20:04:05.123Z",
  "solicitante": null
}]
```

### `GET /api/solicitudes/{radicado}` (detalle propio; 404 si es ajeno)
```json
{
  "radicado": "MOS-2026-000001",
  "estado": "EN_REVISION",
  "fechaRadicacion": "2026-12-08T20:04:05.123Z",
  "fechaRevision": null,
  "motivoRechazo": null,
  "tipoModificacion": { "codigo": "AMPLIACION", "nombre": "Ampliación" },
  "descripcion": "Ampliación de una habitación en el segundo piso.",
  "areaM2": 18.50,
  "predio": { "numeroPredial": "MOSQ-DEMO-0001", "direccion": "Calle Ficticia 1 # 2-3, Mosquera (demo)" },
  "solicitante": null,
  "anexos": [{ "id": "0f8e…", "nombre": "planos.pdf", "tipoContenido": "application/pdf", "tamanoBytes": 20480 }],
  "actuaciones": [{
    "fecha": "2026-12-08T20:04:05.123Z",
    "accion": "RADICACION",
    "estadoAnterior": null,
    "estadoNuevo": "RADICADA",
    "observacion": null,
    "actorRol": "CIUDADANO",
    "actorNombre": null
  }],
  "liquidacion": {
    "referencia": "PAG-2026-000001",
    "valor": 125000.00,
    "moneda": "COP",
    "estado": "PENDIENTE",
    "fechaPago": null,
    "transaccionId": null,
    "puedePagar": true
  },
  "version": 1
}
```
- Para el ciudadano, `solicitante` y `actorNombre` son `null` (FR-024).
- `puedePagar` = liquidación PENDIENTE y solicitud no RECHAZADA.

### `GET /api/solicitudes/{radicado}/anexos/{anexoId}`
Descarga el archivo (`Content-Disposition: attachment`). 404 si la solicitud o el anexo son ajenos.

## Bandeja del funcionario (FUNCIONARIO)

### `GET /api/bandeja?estado=`
Todas las solicitudes, de la más antigua a la más reciente; `estado` opcional. Mismo formato de
la lista del ciudadano, con `solicitante`:
```json
{ "nombre": "Ana Demo", "correo": "ana.demo@demo.mosquera.test" }
```

### `GET /api/bandeja/{radicado}`
Mismo formato del detalle, con `solicitante` y `actorNombre` diligenciados.

### `GET /api/bandeja/{radicado}/anexos/{anexoId}`
Descarga del anexo.

### `POST /api/bandeja/{radicado}/transiciones`
```json
{ "accion": "RECHAZAR", "estadoEsperado": "EN_REVISION", "observacion": "Faltan planos firmados por un profesional." }
```
- 200 con el detalle actualizado.
- 400 si `RECHAZAR` no trae motivo de 10 a 500 caracteres, o si la observación supera 500.
- 409 `Transición no permitida` (por ejemplo, APROBAR desde RADICADA o cualquier cambio desde un
  estado final) o `La solicitud cambió de estado` (si `estadoEsperado` no coincide).

## Pagos

### `POST /api/pagos/confirmaciones` (webhook de la pasarela; sin sesión ni CSRF)
Encabezado `X-Firma-Pasarela: sha256=<hex>`: HMAC-SHA256 del cuerpo exacto con el secreto
compartido (`PORTAL_PASARELA_SECRETO`).
```json
{
  "transaccionId": "TX-7f3a9c2e",
  "referencia": "PAG-2026-000001",
  "valor": 125000.00,
  "moneda": "COP",
  "resultado": "APROBADA",
  "fechaTransaccion": "2026-12-08T20:10:00Z"
}
```
- 200 siempre que la firma y el formato sean válidos:
```json
{ "transaccionId": "TX-7f3a9c2e", "resultado": "APLICADA", "duplicada": false, "motivoNovedad": null }
```
  En un reenvío idéntico: `resultado` repite el resultado original y `duplicada` es `true`.
- 401 si la firma falta o no es válida (no se registra nada). 400 si el cuerpo es inválido.

## Pasarela simulada (CIUDADANO; solo si `portal.pasarela-simulada.habilitada=true`)

### `POST /api/simulador-pasarela/transacciones`
Petición: `{ "referencia": "PAG-2026-000001", "valor": 125000.00, "resultado": "APROBADA" }`.
Crea una transacción, firma la notificación y la envía por HTTP al webhook. Respuesta 200:
```json
{ "transaccionId": "TX-7f3a9c2e", "estadoHttpPortal": 200, "respuestaPortal": { "transaccionId": "TX-7f3a9c2e", "resultado": "APLICADA", "duplicada": false, "motivoNovedad": null } }
```

### `POST /api/simulador-pasarela/transacciones/{transaccionId}/reenvios`
Reenvía exactamente la misma notificación. Respuesta 200 con el mismo formato; en el portal queda
`duplicada: true` y no se crea otro pago.
