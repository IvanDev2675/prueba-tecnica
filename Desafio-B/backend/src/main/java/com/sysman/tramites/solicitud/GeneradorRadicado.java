package com.sysman.tramites.solicitud;

import java.time.Instant;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.sysman.tramites.comun.PortalProperties;

/**
 * Radicado MOS-AAAA-NNNNNN con el consecutivo de una secuencia de PostgreSQL (D6,
 * FR-011).
 */
@Component
public class GeneradorRadicado {

	private final SolicitudRepository solicitudes;

	private final PortalProperties propiedades;

	GeneradorRadicado(SolicitudRepository solicitudes, PortalProperties propiedades) {
		this.solicitudes = solicitudes;
		this.propiedades = propiedades;
	}

	public String siguiente(Instant ahora) {
		int anio = ahora.atZone(propiedades.zona()).getYear();
		return formatear(anio, solicitudes.siguienteConsecutivoRadicado());
	}

	static String formatear(int anio, long consecutivo) {
		return String.format(Locale.ROOT, "MOS-%04d-%06d", anio, consecutivo);
	}

	static String referenciaDePago(String radicado) {
		return "PAG-" + radicado.substring("MOS-".length());
	}

}