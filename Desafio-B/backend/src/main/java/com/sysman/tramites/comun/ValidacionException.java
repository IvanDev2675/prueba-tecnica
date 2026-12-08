package com.sysman.tramites.comun;

import java.util.List;

/** Regla de negocio o dato inválido: se responde 400 con el detalle por campo. */
public class ValidacionException extends RuntimeException {

	private final transient List<ErrorCampo> errores;

	public ValidacionException(List<ErrorCampo> errores) {
		super("Datos inválidos");
		this.errores = List.copyOf(errores);
	}

	public ValidacionException(String campo, String mensaje) {
		this(List.of(new ErrorCampo(campo, mensaje)));
	}

	public List<ErrorCampo> getErrores() {
		return errores;
	}

}