package com.sysman.tramites.comun;

import java.math.BigDecimal;
import java.time.ZoneId;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Parámetros del trámite, configurables por ambiente sin cambiar el código (NFR-007). */
@ConfigurationProperties(prefix = "portal")
public record PortalProperties(String zonaHoraria, Anexos anexos, Liquidacion liquidacion, Pasarela pasarela,
		PasarelaSimulada pasarelaSimulada) {

	public ZoneId zona() {
		return ZoneId.of(zonaHoraria);
	}

	public record Anexos(String directorio) {
	}

	public record Liquidacion(BigDecimal valor, String moneda) {
	}

	public record Pasarela(String secreto) {
	}

	public record PasarelaSimulada(boolean habilitada, String urlWebhook) {
	}

}