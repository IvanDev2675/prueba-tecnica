package com.sysman.tramites.predio;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sysman.tramites.seguridad.UsuarioAutenticado;

@RestController
class PredioController {

	private final PredioRepository predios;

	PredioController(PredioRepository predios) {
		this.predios = predios;
	}

	@GetMapping("/api/predios")
	@Transactional(readOnly = true)
	List<PredioResponse> misPredios(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return predios.buscarDePropietario(usuario.getId()).stream().map(PredioResponse::de).toList();
	}

}