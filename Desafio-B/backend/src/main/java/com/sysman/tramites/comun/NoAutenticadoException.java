package com.sysman.tramites.comun;

public class NoAutenticadoException extends RuntimeException {

	private final String titulo;

	public NoAutenticadoException(String titulo, String detalle) {
		super(detalle);
		this.titulo = titulo;
	}

	public String getTitulo() {
		return titulo;
	}

}