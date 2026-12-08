package com.sysman.tramites.solicitud;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.sysman.tramites.comun.ValidacionException;
import com.sysman.tramites.predio.Predio;
import com.sysman.tramites.usuario.Usuario;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Solicitud de permiso de modificación de predio. Concentra las reglas de transición de
 * estados y registra una actuación por cada cambio, para que se puedan probar sin base de
 * datos.
 */
@Entity
@Table(name = "solicitud")
public class Solicitud {

	public static final int MOTIVO_MINIMO = 10;

	public static final int MOTIVO_MAXIMO = 500;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 20)
	private String radicado;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ciudadano_id")
	private Usuario ciudadano;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "predio_id")
	private Predio predio;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "tipo_modificacion")
	private TipoModificacion tipoModificacion;

	@Column(nullable = false, length = 1000)
	private String descripcion;

	@Column(name = "area_m2", nullable = false, precision = 7, scale = 2)
	private BigDecimal areaM2;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private EstadoSolicitud estado;

	@Column(name = "fecha_radicacion", nullable = false)
	private Instant fechaRadicacion;

	@Column(name = "fecha_revision")
	private Instant fechaRevision;

	@Column(name = "motivo_rechazo", length = 500)
	private String motivoRechazo;

	@Column(name = "autorizacion_datos_en", nullable = false)
	private Instant autorizacionDatosEn;

	@Column(name = "clave_idempotencia", nullable = false)
	private UUID claveIdempotencia;

	@Version
	private Long version;

	@OneToMany(mappedBy = "solicitud", cascade = CascadeType.PERSIST)
	@OrderBy("creadoEn ASC")
	private List<Anexo> anexos = new ArrayList<>();

	@OneToMany(mappedBy = "solicitud", cascade = CascadeType.PERSIST)
	@OrderBy("fecha ASC, id ASC")
	private List<Actuacion> actuaciones = new ArrayList<>();

	protected Solicitud() {
	}

	public static Solicitud radicar(String radicado, Usuario ciudadano, Predio predio, TipoModificacion tipo,
			String descripcion, BigDecimal areaM2, UUID claveIdempotencia, Instant ahora) {
		Solicitud solicitud = new Solicitud();
		solicitud.radicado = radicado;
		solicitud.ciudadano = ciudadano;
		solicitud.predio = predio;
		solicitud.tipoModificacion = tipo;
		solicitud.descripcion = descripcion;
		solicitud.areaM2 = areaM2;
		solicitud.claveIdempotencia = claveIdempotencia;
		solicitud.estado = EstadoSolicitud.RADICADA;
		solicitud.fechaRadicacion = ahora;
		solicitud.autorizacionDatosEn = ahora;
		solicitud.agregarActuacion(AccionActuacion.RADICACION, null, EstadoSolicitud.RADICADA, ciudadano,
				ActorRol.CIUDADANO, null, ahora);
		return solicitud;
	}

	public Anexo adjuntar(UUID id, String nombre, String tipoContenido, long tamanoBytes, String sha256, String ruta,
			Instant ahora) {
		Anexo anexo = new Anexo(id, this, nombre, tipoContenido, tamanoBytes, sha256, ruta, ahora);
		anexos.add(anexo);
		return anexo;
	}

	public Actuacion iniciarRevision(Usuario funcionario, String observacion, Instant ahora) {
		return cambiarEstado(EstadoSolicitud.EN_REVISION, AccionActuacion.INICIO_REVISION, funcionario,
				normalizar(observacion), ahora);
	}

	/** La fecha de revisión se registra con la decisión del funcionario (FR-019). */
	public Actuacion aprobar(Usuario funcionario, String observacion, Instant ahora) {
		Actuacion actuacion = cambiarEstado(EstadoSolicitud.APROBADA, AccionActuacion.APROBACION, funcionario,
				normalizar(observacion), ahora);
		this.fechaRevision = ahora;
		return actuacion;
	}

	/** Rechazar exige un motivo que el ciudadano podrá leer (FR-021). */
	public Actuacion rechazar(Usuario funcionario, String motivo, Instant ahora) {
		validarTransicion(EstadoSolicitud.RECHAZADA);
		String motivoNormalizado = motivo == null ? "" : motivo.strip();
		if (motivoNormalizado.length() < MOTIVO_MINIMO || motivoNormalizado.length() > MOTIVO_MAXIMO) {
			throw new ValidacionException("observacion", "El motivo del rechazo debe tener entre 10 y 500 caracteres.");
		}
		Actuacion actuacion = cambiarEstado(EstadoSolicitud.RECHAZADA, AccionActuacion.RECHAZO, funcionario,
				motivoNormalizado, ahora);
		this.fechaRevision = ahora;
		this.motivoRechazo = motivoNormalizado;
		return actuacion;
	}

	/**
	 * El pago no cambia el estado del trámite; solo queda en el historial (FR-020,
	 * FR-023).
	 */
	public Actuacion registrarPagoConfirmado(String transaccionId, Instant ahora) {
		return agregarActuacion(AccionActuacion.PAGO_CONFIRMADO, estado, estado, null, ActorRol.PASARELA,
				"Pago verificado. Transacción " + transaccionId + ".", ahora);
	}

	public Optional<Anexo> anexo(UUID anexoId) {
		return anexos.stream().filter(anexo -> anexo.getId().equals(anexoId)).findFirst();
	}

	private Actuacion cambiarEstado(EstadoSolicitud destino, AccionActuacion accion, Usuario funcionario,
			String observacion, Instant ahora) {
		validarTransicion(destino);
		EstadoSolicitud anterior = this.estado;
		this.estado = destino;
		return agregarActuacion(accion, anterior, destino, funcionario, ActorRol.FUNCIONARIO, observacion, ahora);
	}

	private void validarTransicion(EstadoSolicitud destino) {
		if (!estado.permiteTransicionA(destino)) {
			throw new TransicionNoPermitidaException(estado, destino);
		}
	}

	private Actuacion agregarActuacion(AccionActuacion accion, EstadoSolicitud anterior, EstadoSolicitud nuevo,
			Usuario actor, ActorRol actorRol, String observacion, Instant ahora) {
		Actuacion actuacion = new Actuacion(this, accion, anterior, nuevo, actor, actorRol, observacion, ahora);
		actuaciones.add(actuacion);
		return actuacion;
	}

	private static String normalizar(String texto) {
		return texto == null || texto.isBlank() ? null : texto.strip();
	}

	public Long getId() {
		return id;
	}

	public String getRadicado() {
		return radicado;
	}

	public Usuario getCiudadano() {
		return ciudadano;
	}

	public Predio getPredio() {
		return predio;
	}

	public TipoModificacion getTipoModificacion() {
		return tipoModificacion;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public BigDecimal getAreaM2() {
		return areaM2;
	}

	public EstadoSolicitud getEstado() {
		return estado;
	}

	public Instant getFechaRadicacion() {
		return fechaRadicacion;
	}

	public Instant getFechaRevision() {
		return fechaRevision;
	}

	public String getMotivoRechazo() {
		return motivoRechazo;
	}

	public UUID getClaveIdempotencia() {
		return claveIdempotencia;
	}

	public Long getVersion() {
		return version;
	}

	public List<Anexo> getAnexos() {
		return Collections.unmodifiableList(anexos);
	}

	public List<Actuacion> getActuaciones() {
		return Collections.unmodifiableList(actuaciones);
	}

}