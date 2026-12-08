package com.sysman.tramites.solicitud;

import com.sysman.tramites.comun.ConflictoException;

public class TransicionNoPermitidaException extends ConflictoException {

	public TransicionNoPermitidaException(EstadoSolicitud origen, EstadoSolicitud destino) {
		super("Transición no permitida", "No se puede pasar una solicitud de " + origen + " a " + destino + ".");
	}

}