package com.sysman.tramites.solicitud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.mock.web.MockHttpSession;

import com.jayway.jsonpath.JsonPath;
import com.sysman.tramites.PruebaIntegracion;

/**
 * HT-04 · Historia de usuario 3: revisar, aprobar o rechazar con reglas de transición.
 */
class RevisionSolicitudIT extends PruebaIntegracion {

	private static final String MOTIVO = "Faltan los planos firmados por un profesional.";

	@Test
	void recorridoCompletoHastaAprobadaConFechaDeRevisionEHistorial() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		MockHttpSession laura = sesion(LAURA);

		String bandeja = mvc.perform(get("/api/bandeja").session(laura))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		assertThat(JsonPath.<List<String>>read(bandeja, "$[?(@.radicado == '" + radicado + "')].solicitante.nombre"))
			.containsExactly("Ana Demo (ficticia)");

		transicion(laura, radicado, "INICIAR_REVISION", "RADICADA", null).andExpect(status().isOk())
			.andExpect(jsonPath("$.estado").value("EN_REVISION"))
			.andExpect(jsonPath("$.fechaRevision").value(Matchers.nullValue()));
		transicion(laura, radicado, "APROBAR", "EN_REVISION", "Cumple los requisitos.").andExpect(status().isOk())
			.andExpect(jsonPath("$.estado").value("APROBADA"))
			.andExpect(jsonPath("$.fechaRevision").value(Matchers.notNullValue()))
			.andExpect(jsonPath("$.liquidacion.estado").value("PENDIENTE"))
			.andExpect(jsonPath("$.actuaciones.length()").value(3))
			.andExpect(jsonPath("$.actuaciones[1].accion").value("INICIO_REVISION"))
			.andExpect(jsonPath("$.actuaciones[2].accion").value("APROBACION"))
			.andExpect(jsonPath("$.actuaciones[2].actorNombre").value("Laura Funcionaria (ficticia)"));

		mvc.perform(get("/api/solicitudes/" + radicado).session(sesion(ANA)))
			.andExpect(jsonPath("$.estado").value("APROBADA"))
			.andExpect(jsonPath("$.fechaRevision").value(Matchers.notNullValue()))
			.andExpect(jsonPath("$.actuaciones[2].actorRol").value("FUNCIONARIO"))
			.andExpect(jsonPath("$.actuaciones[2].actorNombre").value(Matchers.nullValue()));
	}

	@Test
	void rechazarConMotivoDejaElMotivoVisibleParaElCiudadano() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		MockHttpSession laura = sesion(LAURA);
		transicion(laura, radicado, "INICIAR_REVISION", "RADICADA", null).andExpect(status().isOk());
		transicion(laura, radicado, "RECHAZAR", "EN_REVISION", MOTIVO).andExpect(status().isOk())
			.andExpect(jsonPath("$.estado").value("RECHAZADA"));

		mvc.perform(get("/api/solicitudes/" + radicado).session(sesion(ANA)))
			.andExpect(jsonPath("$.estado").value("RECHAZADA"))
			.andExpect(jsonPath("$.motivoRechazo").value(MOTIVO))
			.andExpect(jsonPath("$.fechaRevision").value(Matchers.notNullValue()))
			.andExpect(jsonPath("$.liquidacion.puedePagar").value(false));
	}

	@Test
	void rechazarSinMotivoSuficienteResponde400YNoCambiaNada() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		MockHttpSession laura = sesion(LAURA);
		transicion(laura, radicado, "INICIAR_REVISION", "RADICADA", null).andExpect(status().isOk());
		int actuaciones = actuacionesDe(radicado);

		transicion(laura, radicado, "RECHAZAR", "EN_REVISION", null).andExpect(status().isBadRequest());
		transicion(laura, radicado, "RECHAZAR", "EN_REVISION", "corto").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errores[0].mensaje")
				.value("El motivo del rechazo debe tener entre 10 y 500 caracteres."));

		assertThat(estadoDe(radicado)).isEqualTo("EN_REVISION");
		assertThat(actuacionesDe(radicado)).isEqualTo(actuaciones);
	}

	@Test
	void transicionesNoPermitidasResponden409SinCrearActuaciones() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		MockHttpSession laura = sesion(LAURA);

		transicion(laura, radicado, "APROBAR", "RADICADA", null).andExpect(status().isConflict())
			.andExpect(jsonPath("$.title").value("Transición no permitida"));
		transicion(laura, radicado, "RECHAZAR", "RADICADA", MOTIVO).andExpect(status().isConflict());
		assertThat(actuacionesDe(radicado)).isEqualTo(1);

		transicion(laura, radicado, "INICIAR_REVISION", "RADICADA", null).andExpect(status().isOk());
		transicion(laura, radicado, "APROBAR", "EN_REVISION", null).andExpect(status().isOk());
		for (String accion : List.of("INICIAR_REVISION", "APROBAR", "RECHAZAR")) {
			transicion(laura, radicado, accion, "APROBADA", MOTIVO).andExpect(status().isConflict());
		}
		assertThat(estadoDe(radicado)).isEqualTo("APROBADA");
		assertThat(actuacionesDe(radicado)).isEqualTo(3);
	}

	@Test
	void siElEstadoCambioMientrasSeRevisabaResponde409() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		MockHttpSession laura = sesion(LAURA);
		transicion(laura, radicado, "INICIAR_REVISION", "RADICADA", null).andExpect(status().isOk());
		transicion(laura, radicado, "INICIAR_REVISION", "RADICADA", null).andExpect(status().isConflict())
			.andExpect(jsonPath("$.title").value("La solicitud cambió de estado"));
	}

	@Test
	void dosFuncionariosALaVezSoloAplicanUnCambio() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		List<Callable<Integer>> intentos = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			MockHttpSession laura = sesion(LAURA);
			intentos.add(() -> transicion(laura, radicado, "INICIAR_REVISION", "RADICADA", null).andReturn()
				.getResponse()
				.getStatus());
		}
		assertThat(enParalelo(intentos)).containsExactlyInAnyOrder(200, 409);
		assertThat(actuacionesDe(radicado)).isEqualTo(2);
	}

	@Test
	void laBandejaFiltraPorEstado() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		MockHttpSession laura = sesion(LAURA);
		transicion(laura, radicado, "INICIAR_REVISION", "RADICADA", null).andExpect(status().isOk());

		String cuerpo = mvc.perform(get("/api/bandeja").param("estado", "EN_REVISION").session(laura))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		assertThat(JsonPath.<List<String>>read(cuerpo, "$[*].estado")).containsOnly("EN_REVISION");
		assertThat(JsonPath.<List<String>>read(cuerpo, "$[*].radicado")).contains(radicado);
	}

	@Test
	void lasActuacionesNoSePuedenModificarNiBorrarEnLaBaseDeDatos() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		String filtro = "solicitud_id = (select id from solicitud where radicado = ?)";
		assertThatThrownBy(() -> jdbc.update("update actuacion set observacion = 'alterada' where " + filtro, radicado))
			.isInstanceOf(DataAccessException.class)
			.hasMessageContaining("Las actuaciones son inmutables");
		assertThatThrownBy(() -> jdbc.update("delete from actuacion where " + filtro, radicado))
			.isInstanceOf(DataAccessException.class)
			.hasMessageContaining("Las actuaciones son inmutables");
	}

	private String estadoDe(String radicado) {
		return jdbc.queryForObject("select estado from solicitud where radicado = ?", String.class, radicado);
	}

	private int actuacionesDe(String radicado) {
		return contar("select count(*) from actuacion a join solicitud s on s.id = a.solicitud_id where s.radicado = ?",
				radicado);
	}

}