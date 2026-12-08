package com.sysman.tramites.solicitud;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sysman.tramites.anexo.ArchivoRecibido;
import com.sysman.tramites.seguridad.UsuarioAutenticado;
import com.sysman.tramites.solicitud.dto.RadicacionResponse;
import com.sysman.tramites.solicitud.dto.RadicarSolicitudRequest;
import com.sysman.tramites.solicitud.dto.SolicitudDetalle;
import com.sysman.tramites.solicitud.dto.SolicitudResumen;

import jakarta.validation.Valid;

/** Radicación y consulta del ciudadano. El ciudadano siempre es el de la sesión. */
@RestController
@RequestMapping("/api/solicitudes")
class SolicitudController {

	private final RadicacionService radicacion;

	private final ConsultaSolicitudService consulta;

	SolicitudController(RadicacionService radicacion, ConsultaSolicitudService consulta) {
		this.radicacion = radicacion;
		this.consulta = consulta;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	ResponseEntity<RadicacionResponse> radicar(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@Valid @RequestPart("datos") RadicarSolicitudRequest datos,
			@RequestPart(name = "anexos", required = false) List<MultipartFile> anexos) {
		ResultadoRadicacion resultado;
		try {
			resultado = radicacion.radicar(usuario.getId(), datos, convertir(anexos));
		}
		catch (DataIntegrityViolationException e) {
			// Dos envíos simultáneos con la misma clave: gana uno y el otro devuelve ese
			// radicado (FR-012).
			resultado = radicacion.buscarPorClave(usuario.getId(), datos.claveIdempotencia())
				.map(existente -> new ResultadoRadicacion(existente, false))
				.orElseThrow(() -> e);
		}
		RadicacionResponse cuerpo = RadicacionResponse.de(resultado.solicitud());
		URI ubicacion = URI.create("/api/solicitudes/" + cuerpo.radicado());
		return resultado.nueva() ? ResponseEntity.created(ubicacion).body(cuerpo)
				: ResponseEntity.ok().location(ubicacion).body(cuerpo);
	}

	@GetMapping
	List<SolicitudResumen> listar(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@RequestParam(required = false) String radicado) {
		return consulta.listarPropias(usuario.getId(), radicado);
	}

	@GetMapping("/{radicado}")
	SolicitudDetalle detalle(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable String radicado) {
		return consulta.detallePropio(usuario.getId(), radicado);
	}

	@GetMapping("/{radicado}/anexos/{anexoId}")
	ResponseEntity<byte[]> anexo(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable String radicado,
			@PathVariable UUID anexoId) {
		return Descargas.respuesta(consulta.anexoPropio(usuario.getId(), radicado, anexoId));
	}

	private static List<ArchivoRecibido> convertir(List<MultipartFile> anexos) {
		if (anexos == null) {
			return List.of();
		}
		return anexos.stream()
			.filter(archivo -> !(archivo.isEmpty()
					&& (archivo.getOriginalFilename() == null || archivo.getOriginalFilename().isBlank())))
			.map(SolicitudController::leer)
			.toList();
	}

	private static ArchivoRecibido leer(MultipartFile archivo) {
		try {
			return new ArchivoRecibido(archivo.getOriginalFilename(), archivo.getBytes());
		}
		catch (IOException e) {
			throw new UncheckedIOException("No se pudo leer el anexo recibido", e);
		}
	}

}