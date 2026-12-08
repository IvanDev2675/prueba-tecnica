-- Esquema del portal de trámites de Mosquera (prototipo con datos ficticios).
-- Las reglas críticas se refuerzan aquí para que no dependan solo del código.

CREATE TABLE usuario (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    correo          VARCHAR(254) NOT NULL UNIQUE,
    nombre          VARCHAR(120) NOT NULL,
    rol             VARCHAR(20)  NOT NULL CHECK (rol IN ('CIUDADANO', 'FUNCIONARIO')),
    hash_contrasena VARCHAR(100) NOT NULL,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE predio (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    numero_predial VARCHAR(30)  NOT NULL UNIQUE,
    direccion      VARCHAR(200) NOT NULL
);

CREATE TABLE predio_propietario (
    predio_id  BIGINT NOT NULL REFERENCES predio (id),
    usuario_id BIGINT NOT NULL REFERENCES usuario (id),
    PRIMARY KEY (predio_id, usuario_id)
);

CREATE INDEX ix_predio_propietario_usuario ON predio_propietario (usuario_id);

CREATE TABLE tipo_modificacion (
    codigo VARCHAR(40) PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    activo BOOLEAN     NOT NULL DEFAULT TRUE
);

INSERT INTO tipo_modificacion (codigo, nombre) VALUES
    ('AMPLIACION', 'Ampliación'),
    ('REMODELACION', 'Remodelación'),
    ('CERRAMIENTO', 'Cerramiento'),
    ('DEMOLICION_PARCIAL', 'Demolición parcial'),
    ('REFORZAMIENTO_ESTRUCTURAL', 'Reforzamiento estructural');

-- Consecutivo atómico del radicado: nunca se repite; puede dejar saltos.
CREATE SEQUENCE radicado_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE solicitud (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    radicado              VARCHAR(20)   NOT NULL UNIQUE CHECK (radicado ~ '^MOS-[0-9]{4}-[0-9]{6}$'),
    ciudadano_id          BIGINT        NOT NULL REFERENCES usuario (id),
    predio_id             BIGINT        NOT NULL REFERENCES predio (id),
    tipo_modificacion     VARCHAR(40)   NOT NULL REFERENCES tipo_modificacion (codigo),
    descripcion           VARCHAR(1000) NOT NULL CHECK (char_length(descripcion) BETWEEN 20 AND 1000),
    area_m2               NUMERIC(7, 2) NOT NULL CHECK (area_m2 > 0 AND area_m2 <= 10000),
    estado                VARCHAR(20)   NOT NULL CHECK (estado IN ('RADICADA', 'EN_REVISION', 'APROBADA', 'RECHAZADA')),
    fecha_radicacion      TIMESTAMPTZ   NOT NULL,
    fecha_revision        TIMESTAMPTZ,
    motivo_rechazo        VARCHAR(500),
    autorizacion_datos_en TIMESTAMPTZ   NOT NULL,
    clave_idempotencia    UUID          NOT NULL,
    version               BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uq_solicitud_idempotencia UNIQUE (ciudadano_id, clave_idempotencia),
    CONSTRAINT ck_solicitud_fecha_revision
        CHECK ((estado IN ('APROBADA', 'RECHAZADA')) = (fecha_revision IS NOT NULL)),
    CONSTRAINT ck_solicitud_motivo_rechazo
        CHECK ((estado = 'RECHAZADA') = (motivo_rechazo IS NOT NULL))
);

CREATE INDEX ix_solicitud_ciudadano ON solicitud (ciudadano_id, fecha_radicacion DESC);
CREATE INDEX ix_solicitud_estado ON solicitud (estado, fecha_radicacion);

CREATE TABLE anexo (
    id                  UUID PRIMARY KEY,
    solicitud_id        BIGINT       NOT NULL REFERENCES solicitud (id),
    nombre_original     VARCHAR(255) NOT NULL,
    tipo_contenido      VARCHAR(50)  NOT NULL CHECK (tipo_contenido IN ('application/pdf', 'image/jpeg', 'image/png')),
    tamano_bytes        BIGINT       NOT NULL CHECK (tamano_bytes > 0 AND tamano_bytes <= 5242880),
    sha256              VARCHAR(64)  NOT NULL,
    ruta_almacenamiento VARCHAR(300) NOT NULL UNIQUE,
    creado_en           TIMESTAMPTZ  NOT NULL
);

CREATE INDEX ix_anexo_solicitud ON anexo (solicitud_id);

CREATE TABLE actuacion (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    solicitud_id    BIGINT      NOT NULL REFERENCES solicitud (id),
    accion          VARCHAR(30) NOT NULL CHECK (accion IN ('RADICACION', 'INICIO_REVISION', 'APROBACION', 'RECHAZO', 'PAGO_CONFIRMADO')),
    estado_anterior VARCHAR(20),
    estado_nuevo    VARCHAR(20) NOT NULL,
    actor_id        BIGINT REFERENCES usuario (id),
    actor_rol       VARCHAR(20) NOT NULL CHECK (actor_rol IN ('CIUDADANO', 'FUNCIONARIO', 'PASARELA')),
    observacion     VARCHAR(500),
    fecha           TIMESTAMPTZ NOT NULL
);

CREATE INDEX ix_actuacion_solicitud ON actuacion (solicitud_id, fecha, id);

-- El registro de actuaciones es evidencia del trámite: no se modifica ni se borra.
CREATE FUNCTION impedir_cambio_actuacion() RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Las actuaciones son inmutables';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_actuacion_inmutable
    BEFORE UPDATE OR DELETE ON actuacion
    FOR EACH ROW EXECUTE FUNCTION impedir_cambio_actuacion();

CREATE TABLE liquidacion (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    solicitud_id   BIGINT         NOT NULL UNIQUE REFERENCES solicitud (id),
    referencia     VARCHAR(30)    NOT NULL UNIQUE,
    valor          NUMERIC(12, 2) NOT NULL CHECK (valor > 0),
    moneda         VARCHAR(3)     NOT NULL,
    estado         VARCHAR(20)    NOT NULL CHECK (estado IN ('PENDIENTE', 'PAGADA')),
    transaccion_id VARCHAR(64) UNIQUE,
    fecha_pago     TIMESTAMPTZ,
    creada_en      TIMESTAMPTZ    NOT NULL,
    version        BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT ck_liquidacion_pagada
        CHECK ((estado = 'PAGADA') = (transaccion_id IS NOT NULL AND fecha_pago IS NOT NULL))
);

-- Una fila por cada recepción válida del webhook, incluidas duplicadas y novedades.
CREATE TABLE confirmacion_pago (
    id                      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaccion_id          VARCHAR(64)    NOT NULL,
    referencia              VARCHAR(30)    NOT NULL,
    valor                   NUMERIC(12, 2) NOT NULL,
    moneda                  VARCHAR(3)     NOT NULL,
    resultado_pasarela      VARCHAR(20)    NOT NULL CHECK (resultado_pasarela IN ('APROBADA', 'RECHAZADA')),
    fecha_transaccion       TIMESTAMPTZ    NOT NULL,
    huella_mensaje          VARCHAR(64)    NOT NULL,
    resultado_procesamiento VARCHAR(20)    NOT NULL CHECK (resultado_procesamiento IN ('APLICADA', 'DUPLICADA', 'NOVEDAD', 'RECHAZO_REGISTRADO')),
    motivo_novedad          VARCHAR(40) CHECK (motivo_novedad IN ('REFERENCIA_INEXISTENTE', 'VALOR_DISTINTO', 'TRANSACCION_CON_DATOS_DISTINTOS', 'PAGO_ADICIONAL', 'SOLICITUD_RECHAZADA')),
    recibida_en             TIMESTAMPTZ    NOT NULL,
    CONSTRAINT ck_confirmacion_motivo
        CHECK ((resultado_procesamiento = 'NOVEDAD') = (motivo_novedad IS NOT NULL))
);

CREATE INDEX ix_confirmacion_transaccion ON confirmacion_pago (transaccion_id, id);

-- Garantía final de idempotencia: una sola confirmación aplicada por transacción.
CREATE UNIQUE INDEX uq_confirmacion_aplicada
    ON confirmacion_pago (transaccion_id)
    WHERE resultado_procesamiento = 'APLICADA';
