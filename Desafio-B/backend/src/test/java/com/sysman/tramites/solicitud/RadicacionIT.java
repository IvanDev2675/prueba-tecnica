package com.sysman.tramites.solicitud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;

import com.jayway.jsonpath.JsonPath;
import com.sysman.tramites.PruebaIntegracion;

/** HT-02 · Historia de usuario 1: radicar una solicitud sobre un predio propio. */
class RadicacionIT extends PruebaIntegracion {

	private static final String PREDIO_NO_ASOCIADO = "El predio indicado no está asociado a su cuenta.";

	@Test
	void radicacionValidaCreaRadicadoEstadoActuacionYLiquidacion() throws Exception {
		String cuerpo = radicar(sesion(ANA), datosValidos(PREDIO_ANA), pdf("planos.pdf"))
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/solicitudes/MOS-")))
			.andExpect(jsonPath("$.estado").value("RADICADA"))
			.andReturn()
			.getResponse()
			.getContentAsString();
		String radicado = JsonPath.read(cuerpo, "$.radicado");

		assertThat(radicado).matches("^MOS-\\d{4}-\\d{6}$");
		assertThat(contar("select count(*) from solicitud where radicado = ? and estado = 'RADICADA'", radicado))
			.isEqualTo(1);
		assertThat(contar("""
				select count(*) from actuacion a join solicitud s on s.id = a.solicitud_id
				where s.radicado = ? and a.accion = 'RADICACION'""", radicado)).isEqualTo(1);
		assertThat(contar("""
				select count(*) from liquidacion l join solicitud s on s.id = l.solicitud_id
				where s.radicado = ? and l.estado = 'PENDIENTE' and l.valor = 125000.00""", radicado)).isEqualTo(1);
		assertThat(contar("""
				select count(*) from anexo a join solicitud s on s.id = a.solicitud_id
				where s.radicado = ? and length(a.sha256) = 64""", radicado)).isEqualTo(1);
	}

	@Test
	void elCiudadanoPuedeEscribirElNumeroPredialEnLugarDeSeleccionarlo() throws Exception {
		radicar(sesion(ANA), datosValidos("  " + PREDIO_ANA_2 + " "), pdf("planos.pdf"))
			.andExpect(status().isCreated());
	}

	@Test
	void sinAnexosNoSeCreaLaSolicitudNiSeConsumeRadicado() throws Exception {
		MockHttpSession ana = sesion(ANA);
		int antes = solicitudesDe(ANA);
		long consecutivo = ultimoConsecutivo();
		radicar(ana, datosValidos(PREDIO_ANA)).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errores[0].campo").value("anexos"))
			.andExpect(jsonPath("$.errores[0].mensaje").value("Debe adjuntar al menos un soporte."));
		assertThat(solicitudesDe(ANA)).isEqualTo(antes);
		assertThat(ultimoConsecutivo()).isEqualTo(consecutivo);
	}

	@Test
	void anexosInvalidosSeRechazanSinCrearNada() throws Exception {
		MockHttpSession ana = sesion(ANA);
		int antes = solicitudesDe(ANA);
		byte[] ejecutable = "MZ ejecutable ficticio".getBytes(StandardCharsets.US_ASCII);
		byte[] grande = new byte[5 * 1024 * 1024 + 1];
		System.arraycopy(PDF, 0, grande, 0, PDF.length);

		List<MockMultipartFile[]> casos = List.of(
				new MockMultipartFile[] { anexo("virus.pdf", "application/pdf", ejecutable) },
				new MockMultipartFile[] { anexo("programa.exe", "application/octet-stream", PDF) },
				new MockMultipartFile[] { anexo("vacio.pdf", "application/pdf", new byte[0]) },
				new MockMultipartFile[] { anexo("grande.pdf", "application/pdf", grande) }, seisAnexos());
		for (MockMultipartFile[] anexos : casos) {
			radicar(ana, datosValidos(PREDIO_ANA), anexos).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores").isNotEmpty());
		}
		assertThat(solicitudesDe(ANA)).isEqualTo(antes);
	}

	@Test
	void sinAutorizacionDeDatosNoSeRadica() throws Exception {
		Map<String, Object> datos = datosValidos(PREDIO_ANA);
		datos.put("autorizaTratamientoDatos", false);
		radicar(sesion(ANA), datos, pdf("planos.pdf")).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errores[0].campo").value("autorizaTratamientoDatos"));
	}

	@Test
	void predioAjenoEInexistenteRespondenConElMismoMensaje() throws Exception {
		MockHttpSession ana = sesion(ANA);
		radicar(ana, datosValidos(PREDIO_BRUNO), pdf("planos.pdf")).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errores[0].campo").value("numeroPredial"))
			.andExpect(jsonPath("$.errores[0].mensaje").value(PREDIO_NO_ASOCIADO));
		radicar(ana, datosValidos("MOSQ-DEMO-9999"), pdf("planos.pdf")).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errores[0].campo").value("numeroPredial"))
			.andExpect(jsonPath("$.errores[0].mensaje").value(PREDIO_NO_ASOCIADO));
	}

	@Test
	void reenviarElMismoFormularioDevuelveElMismoRadicado() throws Exception {
		MockHttpSession ana = sesion(ANA);
		Map<String, Object> datos = datosValidos(PREDIO_ANA);
		String primero = JsonPath.read(radicar(ana, datos, pdf("planos.pdf")).andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString(), "$.radicado");
		String segundo = JsonPath.read(radicar(ana, datos, pdf("planos.pdf")).andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString(), "$.radicado");
		assertThat(segundo).isEqualTo(primero);
		assertThat(contar("select count(*) from solicitud where clave_idempotencia = ?::uuid",
				datos.get("claveIdempotencia")))
			.isEqualTo(1);
	}

	@Test
	void reenviosSimultaneosDelMismoFormularioCreanUnaSolaSolicitud() throws Exception {
		Map<String, Object> datos = datosValidos(PREDIO_ANA);
		List<Callable<String>> envios = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			MockHttpSession sesion = sesion(ANA);
			envios.add(() -> JsonPath.read(
					radicar(sesion, datos, pdf("planos.pdf")).andReturn().getResponse().getContentAsString(),
					"$.radicado"));
		}
		List<String> radicados = enParalelo(envios);
		assertThat(new HashSet<>(radicados)).hasSize(1);
		assertThat(contar("select count(*) from solicitud where clave_idempotencia = ?::uuid",
				datos.get("claveIdempotencia")))
			.isEqualTo(1);
	}

	@Test
	void diezRadicacionesSimultaneasObtienenRadicadosDistintos() throws Exception {
		List<Callable<String>> envios = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			MockHttpSession sesion = sesion(i % 2 == 0 ? ANA : BRUNO);
			String predio = i % 2 == 0 ? PREDIO_ANA : PREDIO_BRUNO;
			envios.add(() -> radicarValida(sesion, predio));
		}
		Set<String> radicados = new HashSet<>(enParalelo(envios));
		assertThat(radicados).hasSize(10).allMatch(radicado -> radicado.matches("^MOS-\\d{4}-\\d{6}$"));
	}

	private int solicitudesDe(String correo) {
		return contar("select count(*) from solicitud s join usuario u on u.id = s.ciudadano_id where u.correo = ?",
				correo);
	}

	private long ultimoConsecutivo() {
		Long valor = jdbc.queryForObject("select last_value from radicado_seq", Long.class);
		return valor == null ? 0 : valor;
	}

	private static MockMultipartFile[] seisAnexos() {
		MockMultipartFile[] anexos = new MockMultipartFile[6];
		Arrays.setAll(anexos, i -> pdf("plano" + i + ".pdf"));
		return anexos;
	}

}