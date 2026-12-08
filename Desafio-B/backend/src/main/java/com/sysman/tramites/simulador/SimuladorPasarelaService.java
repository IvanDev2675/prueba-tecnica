package com.sysman.tramites.simulador;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.sysman.tramites.comun.PortalProperties;
import com.sysman.tramites.comun.RecursoNoEncontradoException;
import com.sysman.tramites.pago.FirmaPasarela;
import com.sysman.tramites.pago.MensajeConfirmacionPago;
import com.sysman.tramites.pago.RespuestaConfirmacion;
import com.sysman.tramites.pago.ResultadoPasarela;

import tools.jackson.databind.json.JsonMapper;

/**
 * Pasarela de pagos simulada (D10). Firma la notificación y la envía por HTTP al webhook,
 * como haría una pasarela real; guarda el cuerpo para poder reenviarlo idéntico y
 * demostrar el duplicado.
 */
@Service
@ConditionalOnBooleanProperty(name = "portal.pasarela-simulada.habilitada")
class SimuladorPasarelaService {

	private final Map<String, byte[]> notificaciones = new ConcurrentHashMap<>();

	private final FirmaPasarela firma;

	private final JsonMapper json;

	private final PortalProperties propiedades;

	private final Clock reloj;

	private final RestClient cliente = RestClient.create();

	SimuladorPasarelaService(FirmaPasarela firma, JsonMapper json, PortalProperties propiedades, Clock reloj) {
		this.firma = firma;
		this.json = json;
		this.propiedades = propiedades;
		this.reloj = reloj;
	}

	SimulacionPago crear(String referencia, BigDecimal valor, ResultadoPasarela resultado) {
		String transaccionId = "TX-"
				+ UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
		MensajeConfirmacionPago mensaje = new MensajeConfirmacionPago(transaccionId, referencia,
				valor.setScale(2, RoundingMode.HALF_UP), propiedades.liquidacion().moneda(), resultado,
				reloj.instant());
		byte[] cuerpo = json.writeValueAsBytes(mensaje);
		notificaciones.put(transaccionId, cuerpo);
		return enviar(transaccionId, cuerpo);
	}

	SimulacionPago reenviar(String transaccionId) {
		byte[] cuerpo = notificaciones.get(transaccionId);
		if (cuerpo == null) {
			throw new RecursoNoEncontradoException("La pasarela simulada no tiene esa transacción.");
		}
		return enviar(transaccionId, cuerpo);
	}

	private SimulacionPago enviar(String transaccionId, byte[] cuerpo) {
		return cliente.post()
			.uri(urlWebhook())
			.contentType(MediaType.APPLICATION_JSON)
			.header(FirmaPasarela.ENCABEZADO, firma.firmar(cuerpo))
			.body(cuerpo)
			.exchange((peticion, respuesta) -> {
				int estado = respuesta.getStatusCode().value();
				RespuestaConfirmacion confirmacion = estado == 200
						? json.readValue(respuesta.getBody(), RespuestaConfirmacion.class) : null;
				return new SimulacionPago(transaccionId, estado, confirmacion);
			});
	}

	/**
	 * Si no se configura, usa el mismo servidor que atiende la petición (útil en local y
	 * en pruebas).
	 */
	private String urlWebhook() {
		String configurada = propiedades.pasarelaSimulada().urlWebhook();
		if (configurada != null && !configurada.isBlank()) {
			return configurada;
		}
		return ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/pagos/confirmaciones").toUriString();
	}

	record SimulacionPago(String transaccionId, int estadoHttpPortal, RespuestaConfirmacion respuestaPortal) {
	}

}