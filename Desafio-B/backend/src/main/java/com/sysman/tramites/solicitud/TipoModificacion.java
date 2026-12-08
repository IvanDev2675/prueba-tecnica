package com.sysman.tramites.solicitud;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tipo_modificacion")
public class TipoModificacion {

	@Id
	@Column(length = 40)
	private String codigo;

	@Column(nullable = false, length = 80)
	private String nombre;

	@Column(nullable = false)
	private boolean activo;

	protected TipoModificacion() {
	}

	public TipoModificacion(String codigo, String nombre) {
		this.codigo = codigo;
		this.nombre = nombre;
		this.activo = true;
	}

	public String getCodigo() {
		return codigo;
	}

	public String getNombre() {
		return nombre;
	}

	public boolean isActivo() {
		return activo;
	}

}