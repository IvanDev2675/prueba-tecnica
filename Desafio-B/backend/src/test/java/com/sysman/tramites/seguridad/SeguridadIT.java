package com.sysman.tramites.seguridad;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import com.sysman.tramites.PruebaIntegracion;

/** HT-01: autenticación, autorización por rol y CSRF (FR-001 a FR-005). */
class SeguridadIT extends PruebaIntegracion {

	@Test
	void sinSesionLaApiResponde401() throws Exception {
		mvc.perform(get("/api/solicitudes"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.title").value("No autenticado"));
		mvc.perform(get("/api/bandeja")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/tipos-modificacion")).andExpect(status().isUnauthorized());
	}

	@Test
	void credencialesInvalidasResponden401ConMensajeGenerico() throws Exception {
		mvc.perform(post("/api/auth/login").with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content(json.writeValueAsString(Map.of("correo", ANA, "contrasena", "incorrecta"))))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.title").value("Credenciales inválidas"));
		mvc.perform(post("/api/auth/login").with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content(json.writeValueAsString(Map.of("correo", "no.existe@demo.mosquera.test", "contrasena", "x"))))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.title").value("Credenciales inválidas"));
	}

	@Test
	void loginValidoDevuelveElRolYCreaLaSesion() throws Exception {
		MockHttpSession sesion = sesion(LAURA);
		mvc.perform(get("/api/auth/sesion").session(sesion))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.autenticado").value(true))
			.andExpect(jsonPath("$.usuario.rol").value("FUNCIONARIO"));
	}

	@Test
	void unCiudadanoNoPuedeVerLaBandejaNiCambiarEstados() throws Exception {
		MockHttpSession ana = sesion(ANA);
		mvc.perform(get("/api/bandeja").session(ana)).andExpect(status().isForbidden());
		transicion(ana, "MOS-2026-000001", "APROBAR", "EN_REVISION", null).andExpect(status().isForbidden());
	}

	@Test
	void unFuncionarioNoPuedeRadicar() throws Exception {
		radicar(sesion(LAURA), datosValidos(PREDIO_ANA), pdf("planos.pdf")).andExpect(status().isForbidden());
	}

	@Test
	void sinTokenCsrfNoSeAceptanCambios() throws Exception {
		mvc.perform(multipart("/api/solicitudes").file(parteDatos(datosValidos(PREDIO_ANA)))
			.file(pdf("planos.pdf"))
			.session(sesion(ANA)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.title").value("Token de seguridad inválido"));
	}

	@Test
	void elEstadoDeSaludEsPublico() throws Exception {
		mvc.perform(get("/actuator/health")).andExpect(status().isOk());
	}

}