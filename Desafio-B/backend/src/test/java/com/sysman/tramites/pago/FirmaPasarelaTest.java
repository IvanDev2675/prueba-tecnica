package com.sysman.tramites.pago;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class FirmaPasarelaTest {

	private final FirmaPasarela firma = new FirmaPasarela("secreto-de-prueba");

	private final byte[] cuerpo = "{\"transaccionId\":\"TX-1\"}".getBytes(StandardCharsets.UTF_8);

	@Test
	void unaFirmaPropiaEsValida() {
		assertThat(firma.esValida(cuerpo, firma.firmar(cuerpo))).isTrue();
	}

	@Test
	void unCuerpoAlteradoInvalidaLaFirma() {
		String firmaOriginal = firma.firmar(cuerpo);
		byte[] alterado = "{\"transaccionId\":\"TX-2\"}".getBytes(StandardCharsets.UTF_8);
		assertThat(firma.esValida(alterado, firmaOriginal)).isFalse();
	}

	@Test
	void unaFirmaConOtroSecretoNoEsValida() {
		String ajena = new FirmaPasarela("otro-secreto").firmar(cuerpo);
		assertThat(firma.esValida(cuerpo, ajena)).isFalse();
	}

	@Test
	void encabezadosMalFormadosNoSonValidos() {
		assertThat(firma.esValida(cuerpo, null)).isFalse();
		assertThat(firma.esValida(cuerpo, "")).isFalse();
		assertThat(firma.esValida(cuerpo, "md5=abc")).isFalse();
		assertThat(firma.esValida(cuerpo, "sha256=no-es-hex")).isFalse();
	}

}