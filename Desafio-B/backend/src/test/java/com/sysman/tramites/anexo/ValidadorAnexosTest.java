package com.sysman.tramites.anexo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.sysman.tramites.comun.ErrorCampo;
import com.sysman.tramites.comun.ValidacionException;

class ValidadorAnexosTest {

	private static final byte[] PDF = "%PDF-1.4\n%prueba\n".getBytes(StandardCharsets.US_ASCII);

	private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x01 };

	private final ValidadorAnexos validador = new ValidadorAnexos();

	@Test
	void sinAnexosSeRechaza() {
		assertErrores(List.of(), new ErrorCampo("anexos", "Debe adjuntar al menos un soporte."));
		assertErrores(null, new ErrorCampo("anexos", "Debe adjuntar al menos un soporte."));
	}

	@Test
	void masDeCincoAnexosSeRechaza() {
		List<ArchivoRecibido> seis = Collections.nCopies(6, new ArchivoRecibido("plano.pdf", PDF));
		assertErrores(seis, new ErrorCampo("anexos", "Puede adjuntar máximo 5 soportes."));
	}

	@Test
	void pdfValidoQuedaConTipoYHuella() {
		List<ArchivoValidado> validos = validador.validar(List.of(new ArchivoRecibido("plano.pdf", PDF)));
		assertThat(validos).singleElement().satisfies(archivo -> {
			assertThat(archivo.tipo()).isEqualTo(TipoArchivo.PDF);
			assertThat(archivo.sha256()).hasSize(64);
			assertThat(archivo.nombre()).isEqualTo("plano.pdf");
		});
	}

	@Test
	void extensionNoPermitidaSeRechaza() {
		assertErrores(List.of(new ArchivoRecibido("plano.exe", PDF)),
				new ErrorCampo("anexos[0]", "plano.exe: tipo no permitido. Use PDF, JPG o PNG."));
	}

	@Test
	void ejecutableRenombradoComoPdfSeRechazaPorSuContenido() {
		byte[] ejecutable = "MZ ejecutable".getBytes(StandardCharsets.US_ASCII);
		assertErrores(List.of(new ArchivoRecibido("plano.pdf", ejecutable)),
				new ErrorCampo("anexos[0]", "plano.pdf: el contenido no corresponde a un archivo PDF válido."));
	}

	@Test
	void imagenPngConExtensionPdfSeRechaza() {
		assertErrores(List.of(new ArchivoRecibido("foto.pdf", PNG)),
				new ErrorCampo("anexos[0]", "foto.pdf: el contenido no corresponde a un archivo PDF válido."));
	}

	@Test
	void archivoVacioSeRechaza() {
		assertErrores(List.of(new ArchivoRecibido("vacio.pdf", new byte[0])),
				new ErrorCampo("anexos[0]", "vacio.pdf: el archivo está vacío."));
	}

	@Test
	void archivoDeMasDe5MbSeRechazaYDe5MbExactosSeAcepta() {
		byte[] limite = conCabeceraPdf(ValidadorAnexos.MAXIMO_BYTES_ARCHIVO);
		byte[] excedido = conCabeceraPdf(ValidadorAnexos.MAXIMO_BYTES_ARCHIVO + 1);
		assertThat(validador.validar(List.of(new ArchivoRecibido("limite.pdf", limite)))).hasSize(1);
		assertErrores(List.of(new ArchivoRecibido("grande.pdf", excedido)),
				new ErrorCampo("anexos[0]", "grande.pdf: supera el tamaño máximo de 5 MB."));
	}

	@Test
	void reportaCadaArchivoInvalidoConSuPosicion() {
		assertThatThrownBy(() -> validador.validar(List.of(new ArchivoRecibido("a.exe", PDF),
				new ArchivoRecibido("b.pdf", PDF), new ArchivoRecibido("c.pdf", new byte[0]))))
			.isInstanceOf(ValidacionException.class)
			.extracting(e -> ((ValidacionException) e).getErrores().stream().map(ErrorCampo::campo).toList())
			.isEqualTo(List.of("anexos[0]", "anexos[2]"));
	}

	@Test
	void elNombreSeSaneaSinRutasNiCaracteresDeControl() {
		assertThat(ValidadorAnexos.sanearNombre("../../etc/passwd.pdf")).isEqualTo("passwd.pdf");
		assertThat(ValidadorAnexos.sanearNombre("C:\\temp\\planos<1>.pdf")).isEqualTo("planos_1_.pdf");
		assertThat(ValidadorAnexos.sanearNombre("..")).isEqualTo("anexo");
		assertThat(ValidadorAnexos.sanearNombre(null)).isEqualTo("anexo");
	}

	private void assertErrores(List<ArchivoRecibido> archivos, ErrorCampo esperado) {
		assertThatThrownBy(() -> validador.validar(archivos)).isInstanceOf(ValidacionException.class)
			.extracting(e -> ((ValidacionException) e).getErrores())
			.isEqualTo(List.of(esperado));
	}

	private static byte[] conCabeceraPdf(long tamano) {
		byte[] contenido = new byte[(int) tamano];
		Arrays.fill(contenido, (byte) ' ');
		System.arraycopy(PDF, 0, contenido, 0, PDF.length);
		return contenido;
	}

}