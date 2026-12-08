package com.sysman.tramites.solicitud.dto;

import java.time.Instant;

import com.sysman.tramites.solicitud.EstadoSolicitud;
import com.sysman.tramites.solicitud.Solicitud;

public record RadicacionResponse(String radicado, EstadoSolicitud estado, Instant fechaRadicacion) {

	public static RadicacionResponse de(Solicitud solicitud) {
		return new RadicacionResponse(solicitud.getRadicado(), solicitud.getEstado(), solicitud.getFechaRadicacion());
	}

}