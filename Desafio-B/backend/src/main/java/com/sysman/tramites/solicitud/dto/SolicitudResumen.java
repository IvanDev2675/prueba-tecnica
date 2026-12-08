package com.sysman.tramites.solicitud.dto;

import java.time.Instant;

import com.sysman.tramites.solicitud.EstadoLiquidacion;
import com.sysman.tramites.solicitud.EstadoSolicitud;

public record SolicitudResumen(String radicado, String numeroPredial, String direccionPredio, String tipoModificacion,
		EstadoSolicitud estado, EstadoLiquidacion estadoPago, Instant fechaRadicacion, SolicitanteDto solicitante) {
}