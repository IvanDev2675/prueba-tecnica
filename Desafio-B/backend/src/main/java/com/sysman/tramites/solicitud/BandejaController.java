package com.sysman.tramites.solicitud;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sysman.tramites.seguridad.UsuarioAutenticado;
import com.sysman.tramites.solicitud.dto.SolicitudDetalle;
import com.sysman.tramites.solicitud.dto.SolicitudResumen;
import com.sysman.tramites.solicitud.dto.TransicionRequest;

import jakarta.validation.Valid;

/** Bandeja del funcionario; el acceso por rol lo impone la configuración de seguridad. */
@RestController
@RequestMapping("/api/bandeja")
class BandejaController {

	private final ConsultaSolicitudService consulta;

	private final RevisionService revision;

	BandejaController(ConsultaSolicitudService consulta, RevisionService revision) {
		this.consulta = consulta;
		this.revision = revision;
	}

	@GetMapping
	List<SolicitudResumen> listar(@RequestParam(required = false) EstadoSolicitud estado) {
		return consulta.listarBandeja(estado);
	}

	@GetMapping("/{radicado}")
	SolicitudDetalle detalle(@PathVariable String radicado) {
		return consulta.detalleBandeja(radicado);
	}

	@GetMapping("/{radicado}/anexos/{anexoId}")
	ResponseEntity<byte[]> anexo(@PathVariable String radicado, @PathVariable UUID anexoId) {
		return Descargas.respuesta(consulta.anexoBandeja(radicado, anexoId));
	}

	@PostMapping("/{radicado}/transiciones")
	SolicitudDetalle transicionar(@AuthenticationPrincipal UsuarioAutenticado funcionario,
			@PathVariable String radicado, @Valid @RequestBody TransicionRequest cambio) {
		return revision.transicionar(funcionario.getId(), radicado, cambio);
	}

}