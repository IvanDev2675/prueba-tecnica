package com.sysman.tramites.solicitud;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GeneradorRadicadoTest {

	@Test
	void formateaElRadicadoConAnioYConsecutivoDeSeisDigitos() {
		assertThat(GeneradorRadicado.formatear(2026, 1)).isEqualTo("MOS-2026-000001");
		assertThat(GeneradorRadicado.formatear(2027, 123456)).isEqualTo("MOS-2027-123456");
	}

	@Test
	void laReferenciaDePagoSeDerivaDelRadicado() {
		assertThat(GeneradorRadicado.referenciaDePago("MOS-2026-000123")).isEqualTo("PAG-2026-000123");
	}

}