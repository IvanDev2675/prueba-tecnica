package com.sysman.tramites.solicitud.dto;

import com.sysman.tramites.solicitud.TipoModificacion;

public record TipoModificacionDto(String codigo, String nombre) {

	public static TipoModificacionDto de(TipoModificacion tipo) {
		return new TipoModificacionDto(tipo.getCodigo(), tipo.getNombre());
	}

}