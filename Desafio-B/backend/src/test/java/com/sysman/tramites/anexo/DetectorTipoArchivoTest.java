package com.sysman.tramites.anexo;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class DetectorTipoArchivoTest {

	@Test
	void detectaPdfPorSuFirma() {
		assertThat(DetectorTipoArchivo.detectar("%PDF-1.7 contenido".getBytes(StandardCharsets.US_ASCII)))
			.contains(TipoArchivo.PDF);
	}

	@Test
	void detectaPngPorSuFirma() {
		byte[] png = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00 };
		assertThat(DetectorTipoArchivo.detectar(png)).contains(TipoArchivo.PNG);
	}

	@Test
	void detectaJpegPorSuFirma() {
		byte[] jpeg = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00 };
		assertThat(DetectorTipoArchivo.detectar(jpeg)).contains(TipoArchivo.JPEG);
	}

	@Test
	void unEjecutableNoEsUnTipoPermitido() {
		assertThat(DetectorTipoArchivo.detectar("MZ\u0090\u0000ejecutable".getBytes(StandardCharsets.ISO_8859_1)))
			.isEmpty();
	}

	@Test
	void contenidoCortoOVacioNoSeDetecta() {
		assertThat(DetectorTipoArchivo.detectar(new byte[] { '%', 'P' })).isEmpty();
		assertThat(DetectorTipoArchivo.detectar(new byte[0])).isEmpty();
		assertThat(DetectorTipoArchivo.detectar(null)).isEmpty();
	}

}