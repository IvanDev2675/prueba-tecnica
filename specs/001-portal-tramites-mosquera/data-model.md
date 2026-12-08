# Modelo de datos

PostgreSQL 17. Los scripts viven en `Desafio-B/backend/src/main/resources/db/migration` (esquema)
y `db/demo` (datos de demostración). Fechas en `TIMESTAMPTZ`; dinero en `NUMERIC(12,2)`.

## Diagrama entidad-relación

```mermaid
erDiagram
  usuario ||--o{ predio_propietario : "es propietario"
  predio ||--o{ predio_propietario : "pertenece a"
  usuario ||--o{ solicitud : "radica"
  predio ||--o{ solicitud : "objeto de"
  tipo_modificacion ||--o{ solicitud : "clasifica"
  solicitud ||--|{ anexo : "tiene 1 a 5"
  solicitud ||--|{ actuacion : "registra"
  solicitud ||--|| liquidacion : "genera"
  usuario |o--o{ actuacion : "realiza"

  usuario {
    bigint id PK
    varchar correo UK
    varchar nombre
    varchar rol "CIUDADANO | FUNCIONARIO"
    varchar hash_contrasena "BCrypt"
  }
  predio {
    bigint id PK
    varchar numero_predial UK
    varchar direccion
  }
  solicitud {
    bigint id PK
    varchar radicado UK "MOS-AAAA-NNNNNN"
    varchar estado
    numeric area_m2
    timestamptz fecha_radicacion
    timestamptz fecha_revision "solo en estado final"
    varchar motivo_rechazo "solo si RECHAZADA"
    uuid clave_idempotencia "UK con ciudadano_id"
    bigint version
  }
  anexo {
    uuid id PK
    varchar nombre_original
    varchar tipo_contenido
    bigint tamano_bytes
    char sha256
  }
  actuacion {
    bigint id PK
    varchar accion
    varchar estado_anterior
    varchar estado_nuevo
    varchar actor_rol
    timestamptz fecha
  }
  liquidacion {
    bigint id PK
    varchar referencia UK
    numeric valor
    varchar estado "PENDIENTE | PAGADA"
    varchar transaccion_id UK
  }
  confirmacion_pago {
    bigint id PK
    varchar transaccion_id
    varchar referencia
    numeric valor
    varchar resultado_procesamiento
    varchar motivo_novedad
  }
```

`confirmacion_pago` no tiene clave foránea a `liquidacion` a propósito: registra también
confirmaciones con referencias inexistentes, que son novedades para conciliación.

## Estados de la solicitud

```mermaid
stateDiagram-v2
  direction LR
  [*] --> RADICADA: radicar (ciudadano)
  RADICADA --> EN_REVISION: iniciar revisión (funcionario)
  EN_REVISION --> APROBADA: aprobar (funcionario)
  EN_REVISION --> RECHAZADA: rechazar con motivo (funcionario)
  APROBADA --> [*]
  RECHAZADA --> [*]
```

## Tablas, reglas y restricciones

### usuario
| Columna | Tipo | Regla |
|---|---|---|
| id | BIGINT identity | PK |
| correo | VARCHAR(254) | único, no nulo |
| nombre | VARCHAR(120) | no nulo |
| rol | VARCHAR(20) | `CHECK IN ('CIUDADANO','FUNCIONARIO')` |
| hash_contrasena | VARCHAR(100) | BCrypt; nunca texto claro |
| activo | BOOLEAN | por defecto verdadero |

### predio y predio_propietario
- `predio(numero_predial UNIQUE, direccion)`.
- `predio_propietario(predio_id, usuario_id)` con PK compuesta: un predio puede tener varios
  propietarios (FR-007, supuesto de la spec).

### tipo_modificacion
Catálogo en la migración de esquema: `AMPLIACION`, `REMODELACION`, `CERRAMIENTO`,
`DEMOLICION_PARCIAL`, `REFORZAMIENTO_ESTRUCTURAL`.

### solicitud
| Columna | Tipo | Regla (requisito) |
|---|---|---|
| radicado | VARCHAR(20) | único; `CHECK` formato `^MOS-[0-9]{4}-[0-9]{6}$` (FR-011) |
| ciudadano_id, predio_id | BIGINT | FK; la propiedad se valida en el servicio (FR-007) |
| tipo_modificacion | VARCHAR(40) | FK al catálogo (FR-008) |
| descripcion | VARCHAR(1000) | `CHECK` 20 a 1.000 caracteres (FR-008) |
| area_m2 | NUMERIC(7,2) | `CHECK > 0 AND <= 10000` (FR-008) |
| estado | VARCHAR(20) | `CHECK IN` los 4 estados (FR-018) |
| fecha_radicacion | TIMESTAMPTZ | no nula |
| fecha_revision | TIMESTAMPTZ | `CHECK` no nula si y solo si el estado es final (FR-019) |
| motivo_rechazo | VARCHAR(500) | `CHECK` no nulo si y solo si RECHAZADA (FR-021) |
| autorizacion_datos_en | TIMESTAMPTZ | no nula: fecha de la autorización (NFR-002) |
| clave_idempotencia | UUID | `UNIQUE (ciudadano_id, clave_idempotencia)` (FR-012) |
| version | BIGINT | control de concurrencia optimista (FR-022) |

Secuencia `radicado_seq` para el consecutivo (D6).

### anexo
| Columna | Regla |
|---|---|
| id UUID | PK; también nombre interno del archivo |
| tipo_contenido | `CHECK IN ('application/pdf','image/jpeg','image/png')` (FR-009) |
| tamano_bytes | `CHECK > 0 AND <= 5242880` (FR-009) |
| sha256 | huella de integridad para el expediente |
| ruta_almacenamiento | única; nunca derivada del nombre original |

### actuacion
- `accion CHECK IN ('RADICACION','INICIO_REVISION','APROBACION','RECHAZO','PAGO_CONFIRMADO')`.
- `actor_rol CHECK IN ('CIUDADANO','FUNCIONARIO','PASARELA')`; `actor_id` nulo cuando actúa la
  pasarela.
- Trigger `tg_actuacion_inmutable`: `UPDATE` y `DELETE` lanzan error (FR-023, D11).

### liquidacion
| Columna | Regla |
|---|---|
| solicitud_id | único: una liquidación por solicitud (FR-025) |
| referencia | única, `PAG-AAAA-NNNNNN` derivada del radicado |
| valor | `NUMERIC(12,2) CHECK > 0`; valor ficticio configurable (125.000 COP) |
| estado | `PENDIENTE` o `PAGADA` |
| transaccion_id | único; `CHECK` presente si y solo si PAGADA |

### confirmacion_pago
Una fila por cada recepción válida del webhook (FR-028, FR-029).

| Columna | Regla |
|---|---|
| transaccion_id, referencia, valor, moneda, resultado_pasarela, fecha_transaccion | datos recibidos |
| huella_mensaje | SHA-256 del cuerpo recibido (auditoría) |
| resultado_procesamiento | `APLICADA`, `DUPLICADA`, `NOVEDAD` o `RECHAZO_REGISTRADO` |
| motivo_novedad | `REFERENCIA_INEXISTENTE`, `VALOR_DISTINTO`, `TRANSACCION_CON_DATOS_DISTINTOS`, `PAGO_ADICIONAL` o `SOLICITUD_RECHAZADA`; presente si y solo si NOVEDAD |

Índice único parcial: `UNIQUE (transaccion_id) WHERE resultado_procesamiento = 'APLICADA'`.

## Reglas de clasificación de una confirmación de pago

Se evalúan en orden, con candado por transacción y por liquidación (D9):

1. Ya existe una recepción de la misma transacción con los mismos datos → `DUPLICADA`; se responde
   el resultado original.
2. Ya existe una recepción de la misma transacción con datos distintos → `NOVEDAD`
   (`TRANSACCION_CON_DATOS_DISTINTOS`).
3. La referencia no existe → `NOVEDAD` (`REFERENCIA_INEXISTENTE`).
4. La pasarela informa pago rechazado → `RECHAZO_REGISTRADO`; la liquidación sigue Pendiente.
5. La liquidación ya está Pagada con otra transacción → `NOVEDAD` (`PAGO_ADICIONAL`).
6. La solicitud está Rechazada → `NOVEDAD` (`SOLICITUD_RECHAZADA`).
7. El valor o la moneda no coinciden → `NOVEDAD` (`VALOR_DISTINTO`).
8. En otro caso → `APLICADA`: liquidación Pagada y actuación `PAGO_CONFIRMADO`.
