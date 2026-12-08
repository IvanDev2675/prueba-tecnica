package com.sysman.tramites.solicitud;

import java.time.Instant;

import org.hibernate.annotations.Immutable;

import com.sysman.tramites.usuario.Usuario;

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
import jakarta.persistence.Table;

/**
 * Registro inmutable de una acción sobre la solicitud (FR-023); la base también lo
 * impide.
 */
@Entity
@Immutable
@Table(name = "actuacion")
public class Actuacion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "solicitud_id")
	private Solicitud solicitud;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private AccionActuacion accion;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado_anterior", length = 20)
	private EstadoSolicitud estadoAnterior;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado_nuevo", nullable = false, length = 20)
	private EstadoSolicitud estadoNuevo;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "actor_id")
	private Usuario actor;

	@Enumerated(EnumType.STRING)
	@Column(name = "actor_rol", nullable = false, length = 20)
	private ActorRol actorRol;

	@Column(length = 500)
	private String observacion;

	@Column(nullable = false)
	private Instant fecha;

	protected Actuacion() {
	}

	Actuacion(Solicitud solicitud, AccionActuacion accion, EstadoSolicitud estadoAnterior, EstadoSolicitud estadoNuevo,
			Usuario actor, ActorRol actorRol, String observacion, Instant fecha) {
		this.solicitud = solicitud;
		this.accion = accion;
		this.estadoAnterior = estadoAnterior;
		this.estadoNuevo = estadoNuevo;
		this.actor = actor;
		this.actorRol = actorRol;
		this.observacion = observacion;
		this.fecha = fecha;
	}

	public Long getId() {
		return id;
	}

	public AccionActuacion getAccion() {
		return accion;
	}

	public EstadoSolicitud getEstadoAnterior() {
		return estadoAnterior;
	}

	public EstadoSolicitud getEstadoNuevo() {
		return estadoNuevo;
	}

	public Usuario getActor() {
		return actor;
	}

	public ActorRol getActorRol() {
		return actorRol;
	}

	public String getObservacion() {
		return observacion;
	}

	public Instant getFecha() {
		return fecha;
	}

}