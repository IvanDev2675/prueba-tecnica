package com.sysman.tramites.pago;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Cada recepción válida del webhook, incluidas duplicadas y novedades para conciliación.
 */
@Entity
@Immutable
@Table(name = "confirmacion_pago")
public class ConfirmacionPago {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "transaccion_id", nullable = false, length = 64)
	private String transaccionId;

	@Column(nullable = false, length = 30)
	private String referencia;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal valor;

	@Column(nullable = false, length = 3)
	private String moneda;

	@Enumerated(EnumType.STRING)
	@Column(name = "resultado_pasarela", nullable = false, length = 20)
	private ResultadoPasarela resultadoPasarela;

	@Column(name = "fecha_transaccion", nullable = false)
	private Instant fechaTransaccion;

	@Column(name = "huella_mensaje", nullable = false, length = 64)
	private String huellaMensaje;

	@Enumerated(EnumType.STRING)
	@Column(name = "resultado_procesamiento", nullable = false, length = 20)
	private ResultadoConfirmacion resultadoProcesamiento;

	@Enumerated(EnumType.STRING)
	@Column(name = "motivo_novedad", length = 40)
	private MotivoNovedad motivoNovedad;

	@Column(name = "recibida_en", nullable = false)
	private Instant recibidaEn;

	protected ConfirmacionPago() {
	}

	ConfirmacionPago(MensajeConfirmacionPago mensaje, String huellaMensaje, ResultadoConfirmacion resultado,
			MotivoNovedad motivo, Instant recibidaEn) {
		this.transaccionId = mensaje.transaccionId();
		this.referencia = mensaje.referencia();
		this.valor = mensaje.valor();
		this.moneda = mensaje.moneda();
		this.resultadoPasarela = mensaje.resultado();
		this.fechaTransaccion = mensaje.fechaTransaccion();
		this.huellaMensaje = huellaMensaje;
		this.resultadoProcesamiento = resultado;
		this.motivoNovedad = motivo;
		this.recibidaEn = recibidaEn;
	}

	boolean tieneMismosDatos(MensajeConfirmacionPago mensaje) {
		return referencia.equals(mensaje.referencia()) && valor.compareTo(mensaje.valor()) == 0
				&& moneda.equals(mensaje.moneda()) && resultadoPasarela == mensaje.resultado();
	}

	public String getTransaccionId() {
		return transaccionId;
	}

	public ResultadoConfirmacion getResultadoProcesamiento() {
		return resultadoProcesamiento;
	}

	public MotivoNovedad getMotivoNovedad() {
		return motivoNovedad;
	}

}