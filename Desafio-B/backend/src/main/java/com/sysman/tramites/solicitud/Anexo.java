package com.sysman.tramites.solicitud;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "anexo")
public class Anexo {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "solicitud_id")
	private Solicitud solicitud;

	@Column(name = "nombre_original", nullable = false, length = 255)
	private String nombreOriginal;

	@Column(name = "tipo_contenido", nullable = false, length = 50)
	private String tipoContenido;

	@Column(name = "tamano_bytes", nullable = false)
	private long tamanoBytes;

	@Column(nullable = false, length = 64)
	private String sha256;

	@Column(name = "ruta_almacenamiento", nullable = false, unique = true, length = 300)
	private String rutaAlmacenamiento;

	@Column(name = "creado_en", nullable = false)
	private Instant creadoEn;

	protected Anexo() {
	}

	Anexo(UUID id, Solicitud solicitud, String nombreOriginal, String tipoContenido, long tamanoBytes, String sha256,
			String rutaAlmacenamiento, Instant creadoEn) {
		this.id = id;
		this.solicitud = solicitud;
		this.nombreOriginal = nombreOriginal;
		this.tipoContenido = tipoContenido;
		this.tamanoBytes = tamanoBytes;
		this.sha256 = sha256;
		this.rutaAlmacenamiento = rutaAlmacenamiento;
		this.creadoEn = creadoEn;
	}

	public UUID getId() {
		return id;
	}

	public String getNombreOriginal() {
		return nombreOriginal;
	}

	public String getTipoContenido() {
		return tipoContenido;
	}

	public long getTamanoBytes() {
		return tamanoBytes;
	}

	public String getSha256() {
		return sha256;
	}

	public String getRutaAlmacenamiento() {
		return rutaAlmacenamiento;
	}

}