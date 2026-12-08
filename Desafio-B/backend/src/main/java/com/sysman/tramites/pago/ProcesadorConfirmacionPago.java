package com.sysman.tramites.pago;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sysman.tramites.solicitud.EstadoLiquidacion;
import com.sysman.tramites.solicitud.EstadoSolicitud;
import com.sysman.tramites.solicitud.Liquidacion;
import com.sysman.tramites.solicitud.LiquidacionRepository;

/**
 * Aplica cada confirmación de pago como máximo una vez (FR-028) y registra las
 * inconsistencias como novedades para conciliación (FR-029). Reglas de clasificación en
 * data-model.md.
 */
@Service
public class ProcesadorConfirmacionPago {

	private final ConfirmacionPagoRepository confirmaciones;

	private final LiquidacionRepository liquidaciones;

	private final JdbcTemplate jdbc;

	private final Clock reloj;

	ProcesadorConfirmacionPago(ConfirmacionPagoRepository confirmaciones, LiquidacionRepository liquidaciones,
			JdbcTemplate jdbc, Clock reloj) {
		this.confirmaciones = confirmaciones;
		this.liquidaciones = liquidaciones;
		this.jdbc = jdbc;
		this.reloj = reloj;
	}

	@Transactional
	public RespuestaConfirmacion procesar(MensajeConfirmacionPago mensaje, String huellaMensaje) {
		// Serializa las entregas concurrentes de una misma transacción hasta el fin de la
		// transacción.
		jdbc.query("select pg_advisory_xact_lock(hashtextextended(?, 0))", resultado -> null, mensaje.transaccionId());
		Instant ahora = reloj.instant();

		List<ConfirmacionPago> previas = confirmaciones.findByTransaccionIdOrderByIdAsc(mensaje.transaccionId());
		if (!previas.isEmpty()) {
			ConfirmacionPago original = previas.get(0);
			if (original.tieneMismosDatos(mensaje)) {
				registrar(mensaje, huellaMensaje, ResultadoConfirmacion.DUPLICADA, null, ahora);
				return new RespuestaConfirmacion(mensaje.transaccionId(), original.getResultadoProcesamiento(), true,
						original.getMotivoNovedad());
			}
			return novedad(mensaje, huellaMensaje, MotivoNovedad.TRANSACCION_CON_DATOS_DISTINTOS, ahora);
		}

		Optional<Liquidacion> encontrada = liquidaciones.findByReferencia(mensaje.referencia());
		if (encontrada.isEmpty()) {
			return novedad(mensaje, huellaMensaje, MotivoNovedad.REFERENCIA_INEXISTENTE, ahora);
		}
		if (mensaje.resultado() == ResultadoPasarela.RECHAZADA) {
			return registrar(mensaje, huellaMensaje, ResultadoConfirmacion.RECHAZO_REGISTRADO, null, ahora);
		}
		Liquidacion liquidacion = encontrada.get();
		if (liquidacion.getEstado() == EstadoLiquidacion.PAGADA) {
			return novedad(mensaje, huellaMensaje, MotivoNovedad.PAGO_ADICIONAL, ahora);
		}
		if (liquidacion.getSolicitud().getEstado() == EstadoSolicitud.RECHAZADA) {
			return novedad(mensaje, huellaMensaje, MotivoNovedad.SOLICITUD_RECHAZADA, ahora);
		}
		if (liquidacion.getValor().compareTo(mensaje.valor()) != 0
				|| !liquidacion.getMoneda().equals(mensaje.moneda())) {
			return novedad(mensaje, huellaMensaje, MotivoNovedad.VALOR_DISTINTO, ahora);
		}

		liquidacion.registrarPago(mensaje.transaccionId(), mensaje.fechaTransaccion());
		liquidacion.getSolicitud().registrarPagoConfirmado(mensaje.transaccionId(), ahora);
		return registrar(mensaje, huellaMensaje, ResultadoConfirmacion.APLICADA, null, ahora);
	}

	private RespuestaConfirmacion novedad(MensajeConfirmacionPago mensaje, String huella, MotivoNovedad motivo,
			Instant ahora) {
		return registrar(mensaje, huella, ResultadoConfirmacion.NOVEDAD, motivo, ahora);
	}

	private RespuestaConfirmacion registrar(MensajeConfirmacionPago mensaje, String huella,
			ResultadoConfirmacion resultado, MotivoNovedad motivo, Instant ahora) {
		confirmaciones.save(new ConfirmacionPago(mensaje, huella, resultado, motivo, ahora));
		return new RespuestaConfirmacion(mensaje.transaccionId(), resultado, false, motivo);
	}

}