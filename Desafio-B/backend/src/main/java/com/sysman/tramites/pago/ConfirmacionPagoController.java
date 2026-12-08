package com.sysman.tramites.pago;

import java.util.List;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.sysman.tramites.comun.ErrorCampo;
import com.sysman.tramites.comun.Huellas;
import com.sysman.tramites.comun.NoAutenticadoException;
import com.sysman.tramites.comun.ValidacionException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Webhook de la pasarela. La firma se verifica sobre el cuerpo exacto antes de
 * interpretarlo.
 */
@RestController
class ConfirmacionPagoController {

	private final FirmaPasarela firma;

	private final ProcesadorConfirmacionPago procesador;

	private final JsonMapper json;

	private final Validator validador;

	ConfirmacionPagoController(FirmaPasarela firma, ProcesadorConfirmacionPago procesador, JsonMapper json,
			Validator validador) {
		this.firma = firma;
		this.procesador = procesador;
		this.json = json;
		this.validador = validador;
	}

	@PostMapping(path = "/api/pagos/confirmaciones", consumes = MediaType.APPLICATION_JSON_VALUE)
	RespuestaConfirmacion recibir(@RequestBody byte[] cuerpo,
			@RequestHeader(name = FirmaPasarela.ENCABEZADO, required = false) String encabezadoFirma) {
		if (!firma.esValida(cuerpo, encabezadoFirma)) {
			throw new NoAutenticadoException("Firma inválida", "La notificación no está firmada por la pasarela.");
		}
		MensajeConfirmacionPago mensaje;
		try {
			mensaje = json.readValue(cuerpo, MensajeConfirmacionPago.class);
		}
		catch (JacksonException e) {
			throw new ValidacionException("cuerpo", "El mensaje no tiene el formato esperado.");
		}
		Set<ConstraintViolation<MensajeConfirmacionPago>> violaciones = validador.validate(mensaje);
		if (!violaciones.isEmpty()) {
			List<ErrorCampo> errores = violaciones.stream()
				.map(v -> new ErrorCampo(v.getPropertyPath().toString(), v.getMessage()))
				.toList();
			throw new ValidacionException(errores);
		}
		return procesador.procesar(mensaje, Huellas.sha256Hex(cuerpo));
	}

}