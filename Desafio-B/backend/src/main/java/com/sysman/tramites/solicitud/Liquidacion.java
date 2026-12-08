package com.sysman.tramites.solicitud;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Valor a pagar por la solicitud (FR-025). Solo la pasarela la marca como pagada. */
@Entity
@Table(name = "liquidacion")
public class Liquidacion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "solicitud_id", unique = true)
	private Solicitud solicitud;

	@Column(nullable = false, unique = true, length = 30)
	private String referencia;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal valor;

	@Column(nullable = false, length = 3)
	private String moneda;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private EstadoLiquidacion estado;

	@Column(name = "transaccion_id", unique = true, length = 64)
	private String transaccionId;

	@Column(name = "fecha_pago")
	private Instant fechaPago;

	@Column(name = "creada_en", nullable = false)
	private Instant creadaEn;

	@Version
	private Long version;

	protected Liquidacion() {
	}

	public Liquidacion(Solicitud solicitud, String referencia, BigDecimal valor, String moneda, Instant ahora) {
		this.solicitud = solicitud;
		this.referencia = referencia;
		this.valor = valor;
		this.moneda = moneda;
		this.estado = EstadoLiquidacion.PENDIENTE;
		this.creadaEn = ahora;
	}

	public void registrarPago(String transaccionId, Instant fechaPago) {
		if (estado == EstadoLiquidacion.PAGADA) {
			throw new IllegalStateException("La liquidación ya está pagada");
		}
		this.estado = EstadoLiquidacion.PAGADA;
		this.transaccionId = transaccionId;
		this.fechaPago = fechaPago;
	}

	/**
	 * Se ofrece pagar mientras esté pendiente y la solicitud no esté rechazada (FR-026).
	 */
	public boolean admitePago() {
		return estado == EstadoLiquidacion.PENDIENTE && solicitud.getEstado() != EstadoSolicitud.RECHAZADA;
	}

	public Long getId() {
		return id;
	}

	public Solicitud getSolicitud() {
		return solicitud;
	}

	public String getReferencia() {
		return referencia;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public String getMoneda() {
		return moneda;
	}

	public EstadoLiquidacion getEstado() {
		return estado;
	}

	public String getTransaccionId() {
		return transaccionId;
	}

	public Instant getFechaPago() {
		return fechaPago;
	}

}