package com.sysman.tramites.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

import com.sysman.tramites.PruebaIntegracion;

/**
 * Regresión: la SPA quedaba en blanco porque las rutas del navegador también capturaban
 * los archivos /assets/*.js y *.css y devolvían index.html (detectado en la revisión
 * manual).
 */
class EntregaSpaIT extends PruebaIntegracion {

	@Test
	void losArchivosEstaticosSeEntreganConSuTipoYNoComoIndex() throws Exception {
		mvc.perform(get("/assets/prueba-spa.js"))
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith("text/javascript"))
			.andExpect(content().string(Matchers.containsString("recurso estatico de prueba")));
	}

	@Test
	void lasRutasDelNavegadorRecibenIndexHtml() throws Exception {
		for (String ruta : new String[] { "/ingresar", "/ciudadano/solicitudes/MOS-2026-000001",
				"/funcionario/bandeja" }) {
			mvc.perform(get(ruta))
				.andExpect(status().isOk())
				.andExpect(content().string(Matchers.containsString("SPA de prueba")));
		}
		// La raíz la atiende la página de bienvenida de Spring Boot con un forward
		// (MockMvc no lo ejecuta).
		mvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("index.html"));
	}

	@Test
	void unArchivoInexistenteDa404YNoIndexHtml() throws Exception {
		String cuerpo = mvc.perform(get("/assets/no-existe.js"))
			.andExpect(status().isNotFound())
			.andReturn()
			.getResponse()
			.getContentAsString();
		assertThat(cuerpo).doesNotContain("SPA de prueba");
	}

	@Test
	void laReglaDeRutasDistingueNavegadorDeArchivosYApi() {
		assertThat(SpaConfig.esRutaDelNavegador("ciudadano/solicitudes")).isTrue();
		assertThat(SpaConfig.esRutaDelNavegador("assets/index-abc.css")).isFalse();
		assertThat(SpaConfig.esRutaDelNavegador("api/no-existe")).isFalse();
	}

}