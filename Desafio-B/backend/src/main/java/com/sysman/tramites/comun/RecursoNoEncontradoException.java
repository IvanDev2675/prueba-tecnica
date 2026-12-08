package com.sysman.tramites.comun;

/**
 * Recurso inexistente o ajeno: ambos casos responden igual para no revelar datos
 * (FR-004).
 */
public class RecursoNoEncontradoException extends RuntimeException {

	public RecursoNoEncontradoException(String mensaje) {
		super(mensaje);
	}

}