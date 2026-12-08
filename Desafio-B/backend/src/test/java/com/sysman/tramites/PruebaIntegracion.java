package com.sysman.tramites;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import tools.jackson.databind.json.JsonMapper;

/**
 * Base de las pruebas de integración: aplicación completa + PostgreSQL 17 real
 * (Testcontainers) con los datos de demostración. Cada prueba radica sus propias
 * solicitudes para ser independiente.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = { "portal.anexos.directorio=target/anexos-prueba",
		"portal.pasarela.secreto=" + PruebaIntegracion.SECRETO_PASARELA })
public abstract class PruebaIntegracion {

	public static final String SECRETO_PASARELA = "secreto-de-prueba";

	protected static final String ANA = "ana.demo@demo.mosquera.test";

	protected static final String BRUNO = "bruno.demo@demo.mosquera.test";

	protected static final String LAURA = "laura.funcionaria@demo.mosquera.test";

	protected static final String CONTRASENA = "Demo2026*";

	protected static final String PREDIO_ANA = "MOSQ-DEMO-0001";

	protected static final String PREDIO_ANA_2 = "MOSQ-DEMO-0002";

	protected static final String PREDIO_BRUNO = "MOSQ-DEMO-0003";

	protected static final byte[] PDF = "%PDF-1.4\n% documento ficticio de prueba\n"
		.getBytes(StandardCharsets.US_ASCII);

	@Autowired
	protected MockMvc mvc;

	@Autowired
	protected JsonMapper json;

	@Autowired
	protected JdbcTemplate jdbc;

	protected MockHttpSession sesion(String correo) throws Exception {
		MvcResult resultado = mvc
			.perform(post("/api/auth/login").with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(Map.of("correo", correo, "contrasena", CONTRASENA))))
			.andExpect(status().isOk())
			.andReturn();
		return (MockHttpSession) resultado.getRequest().getSession(false);
	}

	protected static MockMultipartFile anexo(String nombre, String tipo, byte[] contenido) {
		return new MockMultipartFile("anexos", nombre, tipo, contenido);
	}

	protected static MockMultipartFile pdf(String nombre) {
		return anexo(nombre, "application/pdf", PDF);
	}

	protected Map<String, Object> datosValidos(String numeroPredial) {
		Map<String, Object> datos = new LinkedHashMap<>();
		datos.put("claveIdempotencia", UUID.randomUUID().toString());
		datos.put("numeroPredial", numeroPredial);
		datos.put("tipoModificacion", "AMPLIACION");
		datos.put("descripcion", "Ampliación de una habitación en el segundo piso (prueba).");
		datos.put("areaM2", 18.5);
		datos.put("autorizaTratamientoDatos", true);
		return datos;
	}

	protected MockMultipartFile parteDatos(Map<String, Object> datos) {
		return new MockMultipartFile("datos", "", MediaType.APPLICATION_JSON_VALUE, json.writeValueAsBytes(datos));
	}

	protected ResultActions radicar(MockHttpSession sesion, Map<String, Object> datos, MockMultipartFile... anexos)
			throws Exception {
		MockMultipartHttpServletRequestBuilder peticion = multipart("/api/solicitudes").file(parteDatos(datos));
		for (MockMultipartFile anexo : anexos) {
			peticion.file(anexo);
		}
		return mvc.perform(peticion.session(sesion).with(csrf()));
	}

	protected String radicarValida(MockHttpSession sesion, String numeroPredial) throws Exception {
		String cuerpo = radicar(sesion, datosValidos(numeroPredial), pdf("planos.pdf")).andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(cuerpo, "$.radicado");
	}

	protected ResultActions transicion(MockHttpSession sesion, String radicado, String accion, String estadoEsperado,
			String observacion) throws Exception {
		Map<String, Object> cambio = new LinkedHashMap<>();
		cambio.put("accion", accion);
		cambio.put("estadoEsperado", estadoEsperado);
		cambio.put("observacion", observacion);
		return mvc.perform(post("/api/bandeja/" + radicado + "/transiciones").session(sesion)
			.with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content(json.writeValueAsString(cambio)));
	}

	protected int contar(String sql, Object... argumentos) {
		Integer total = jdbc.queryForObject(sql, Integer.class, argumentos);
		return total == null ? 0 : total;
	}

	/**
	 * Ejecuta las tareas a la vez, liberándolas juntas para provocar concurrencia real.
	 */
	protected static <T> List<T> enParalelo(List<Callable<T>> tareas) throws Exception {
		ExecutorService hilos = Executors.newFixedThreadPool(tareas.size());
		CountDownLatch largada = new CountDownLatch(1);
		try {
			List<Future<T>> futuros = new ArrayList<>();
			for (Callable<T> tarea : tareas) {
				futuros.add(hilos.submit(() -> {
					largada.await();
					return tarea.call();
				}));
			}
			largada.countDown();
			List<T> resultados = new ArrayList<>();
			for (Future<T> futuro : futuros) {
				resultados.add(futuro.get());
			}
			return resultados;
		}
		finally {
			hilos.shutdownNow();
		}
	}

}