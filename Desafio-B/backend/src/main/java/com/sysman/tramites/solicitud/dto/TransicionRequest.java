package com.sysman.tramites.solicitud.dto;

import com.sysman.tramites.solicitud.AccionTransicion;
import com.sysman.tramites.solicitud.EstadoSolicitud;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * El estado esperado evita aplicar un cambio sobre una solicitud que ya cambió (FR-022).
 */
public record TransicionRequest(@NotNull(message = "Indique la acción.") AccionTransicion accion,
		@NotNull(message = "Indique el estado esperado.") EstadoSolicitud estadoEsperado,
		@Size(max = 500, message = "La observación admite máximo 500 caracteres.") String observacion) {
}