package com.sysman.tramites.solicitud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import com.jayway.jsonpath.JsonPath;
import com.sysman.tramites.PruebaIntegracion;

/** HT-03 · Historia de usuario 2: consultar estado e historial con acceso restringido. */
class ConsultaSolicitudIT extends PruebaIntegracion {

	@Test
	void laListaSoloTieneSolicitudesPropiasDeLaMasRecienteALaMasAntigua() throws Exception {
		MockHttpSession ana = sesion(ANA);
		String primera = radicarValida(ana, PREDIO_ANA);
		String segunda = radicarValida(ana, PREDIO_ANA_2);
		String deBruno = radicarValida(sesion(BRUNO), PREDIO_BRUNO);

		String cuerpo = mvc.perform(get("/api/solicitudes").session(ana))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		List<String> radicados = JsonPath.read(cuerpo, "$[*].radicado");
		assertThat(radicados).contains(primera, segunda).doesNotContain(deBruno);
		assertThat(radicados.indexOf(segunda)).isLessThan(radicados.indexOf(primera));
		assertThat(JsonPath.<List<Object>>read(cuerpo, "$[*].solicitante")).containsOnlyNulls();
	}

	@Test
	void elDetallePropioIncluyeAnexosHistorialYPago() throws Exception {
		MockHttpSession ana = sesion(ANA);
		String radicado = radicarValida(ana, PREDIO_ANA);
		mvc.perform(get("/api/solicitudes/" + radicado).session(ana))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.estado").value("RADICADA"))
			.andExpect(jsonPath("$.fechaRevision").value(Matchers.nullValue()))
			.andExpect(jsonPath("$.solicitante").value(Matchers.nullValue()))
			.andExpect(jsonPath("$.anexos.length()").value(1))
			.andExpect(jsonPath("$.anexos[0].nombre").value("planos.pdf"))
			.andExpect(jsonPath("$.actuaciones.length()").value(1))
			.andExpect(jsonPath("$.actuaciones[0].accion").value("RADICACION"))
			.andExpect(jsonPath("$.actuaciones[0].actorNombre").value(Matchers.nullValue()))
			.andExpect(jsonPath("$.liquidacion.estado").value("PENDIENTE"))
			.andExpect(jsonPath("$.liquidacion.referencia").value("PAG-" + radicado.substring(4)))
			.andExpect(jsonPath("$.liquidacion.puedePagar").value(true));
	}

	@Test
	void unaSolicitudAjenaRespondeIgualQueUnaInexistente() throws Exception {
		String radicadoDeAna = radicarValida(sesion(ANA), PREDIO_ANA);
		MockHttpSession bruno = sesion(BRUNO);

		String ajena = mvc.perform(get("/api/solicitudes/" + radicadoDeAna).session(bruno))
			.andExpect(status().isNotFound())
			.andReturn()
			.getResponse()
			.getContentAsString();
		String inexistente = mvc.perform(get("/api/solicitudes/MOS-2099-999999").session(bruno))
			.andExpect(status().isNotFound())
			.andReturn()
			.getResponse()
			.getContentAsString();

		// "instance" repite la ruta pedida; el resto de la respuesta debe ser idéntico.
		for (String campo : List.of("$.status", "$.title", "$.detail")) {
			Object valorAjena = JsonPath.read(ajena, campo);
			Object valorInexistente = JsonPath.read(inexistente, campo);
			assertThat(valorAjena).isEqualTo(valorInexistente);
		}
		assertThat(ajena).doesNotContain("Ana").doesNotContain(PREDIO_ANA).doesNotContain("anexos");
		mvc.perform(get("/api/solicitudes").param("radicado", radicadoDeAna).session(bruno))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void soloElTitularDescargaSusAnexos() throws Exception {
		MockHttpSession ana = sesion(ANA);
		String radicado = radicarValida(ana, PREDIO_ANA);
		String anexoId = JsonPath.read(mvc.perform(get("/api/solicitudes/" + radicado).session(ana))
			.andReturn()
			.getResponse()
			.getContentAsString(), "$.anexos[0].id");
		String ruta = "/api/solicitudes/" + radicado + "/anexos/" + anexoId;

		mvc.perform(get(ruta).session(ana))
			.andExpect(status().isOk())
			.andExpect(header().string("Content-Disposition", Matchers.startsWith("attachment")))
			.andExpect(content().bytes(PDF));
		mvc.perform(get(ruta).session(sesion(BRUNO))).andExpect(status().isNotFound());
	}

	@Test
	void laBusquedaPorRadicadoDevuelveLaSolicitudPropia() throws Exception {
		MockHttpSession ana = sesion(ANA);
		String radicado = radicarValida(ana, PREDIO_ANA);
		mvc.perform(get("/api/solicitudes").param("radicado", radicado.toLowerCase()).session(ana))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].radicado").value(radicado));
	}

}