package com.sysman.tramites.solicitud.dto;

import java.time.Instant;

import com.sysman.tramites.solicitud.AccionActuacion;
import com.sysman.tramites.solicitud.ActorRol;
import com.sysman.tramites.solicitud.EstadoSolicitud;

public record ActuacionDto(Instant fecha, AccionActuacion accion, EstadoSolicitud estadoAnterior,
		EstadoSolicitud estadoNuevo, String observacion, ActorRol actorRol, String actorNombre) {
}