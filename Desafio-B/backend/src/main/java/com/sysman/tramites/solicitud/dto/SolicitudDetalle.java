package com.sysman.tramites.solicitud.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.sysman.tramites.predio.PredioResponse;
import com.sysman.tramites.solicitud.EstadoSolicitud;

public record SolicitudDetalle(String radicado, EstadoSolicitud estado, Instant fechaRadicacion, Instant fechaRevision,
		String motivoRechazo, TipoModificacionDto tipoModificacion, String descripcion, BigDecimal areaM2,
		PredioResponse predio, SolicitanteDto solicitante, List<AnexoDto> anexos, List<ActuacionDto> actuaciones,
		LiquidacionDto liquidacion, long version) {
}