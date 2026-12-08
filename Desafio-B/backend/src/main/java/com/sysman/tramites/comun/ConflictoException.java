package com.sysman.tramites.comun;

public class ConflictoException extends RuntimeException {

	private final String titulo;

	public ConflictoException(String titulo, String detalle) {
		super(detalle);
		this.titulo = titulo;
	}

	public String getTitulo() {
		return titulo;
	}

}