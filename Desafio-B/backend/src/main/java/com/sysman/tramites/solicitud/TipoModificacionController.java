package com.sysman.tramites.solicitud;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sysman.tramites.solicitud.dto.TipoModificacionDto;

@RestController
class TipoModificacionController {

	private final TipoModificacionRepository tipos;

	TipoModificacionController(TipoModificacionRepository tipos) {
		this.tipos = tipos;
	}

	@GetMapping("/api/tipos-modificacion")
	List<TipoModificacionDto> listar() {
		return tipos.findByActivoTrueOrderByNombre().stream().map(TipoModificacionDto::de).toList();
	}

}