package com.sysman.tramites.solicitud;

/** Máquina de estados del trámite (FR-018). */
public enum EstadoSolicitud {

	RADICADA, EN_REVISION, APROBADA, RECHAZADA;

	public boolean permiteTransicionA(EstadoSolicitud destino) {
		return switch (this) {
			case RADICADA -> destino == EN_REVISION;
			case EN_REVISION -> destino == APROBADA || destino == RECHAZADA;
			case APROBADA, RECHAZADA -> false;
		};
	}

	public boolean esFinal() {
		return this == APROBADA || this == RECHAZADA;
	}

}