package com.sysman.tramites;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.context.TestPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import com.jayway.jsonpath.JsonPath;

/**
 * Recorrido crítico sobre HTTP real, como lo hace el navegador: cookie CSRF, sesión,
 * radicación multipart y pasarela simulada que llama al webhook por HTTP y reenvía la
 * misma confirmación.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "portal.anexos.directorio=target/anexos-prueba-http")
class RecorridoHttpIT {

	private static final byte[] PDF = "%PDF-1.4\n% documento ficticio\n".getBytes();

	@LocalServerPort
	private int puerto;

	private CookieManager cookies;

	private RestClient cliente;

	@BeforeEach
	void prepararNavegador() {
		cookies = new CookieManager();
		HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();
		cliente = RestClient.builder()
			.baseUrl("http://localhost:" + puerto)
			.requestFactory(new JdkClientHttpRequestFactory(http))
			.defaultStatusHandler(estado -> true, (peticion, respuesta) -> {
			})
			.build();
	}

	@Test
	void laSesionEmiteUnaCookieCsrfLegibleParaLaSpa() {
		ResponseEntity<String> respuesta = cliente.get().uri("/api/auth/sesion").retrieve().toEntity(String.class);
		assertThat(respuesta.getStatusCode().value()).isEqualTo(200);
		assertThat(respuesta.getHeaders().get(HttpHeaders.SET_COOKIE))
			.anySatisfy(cookie -> assertThat(cookie).startsWith("XSRF-TOKEN=").doesNotContainIgnoringCase("HttpOnly"));
	}

	@Test
	void sinElEncabezadoCsrfElLoginSeRechaza() {
		cliente.get().uri("/api/auth/sesion").retrieve().toBodilessEntity();
		ResponseEntity<String> respuesta = cliente.post()
			.uri("/api/auth/login")
			.contentType(MediaType.APPLICATION_JSON)
			.body(Map.of("correo", "ana.demo@demo.mosquera.test", "contrasena", "Demo2026*"))
			.retrieve()
			.toEntity(String.class);
		assertThat(respuesta.getStatusCode().value()).isEqualTo(403);
	}

	@Test
	void ciudadanoRadicaPagaYLaConfirmacionReenviadaNoDuplicaElPago() {
		iniciarSesion("ana.demo@demo.mosquera.test");

		String radicado = radicar();
		String detalle = get("/api/solicitudes/" + radicado);
		String referencia = JsonPath.read(detalle, "$.liquidacion.referencia");
		Number valor = JsonPath.read(detalle, "$.liquidacion.valor");

		String pago = post("/api/simulador-pasarela/transacciones",
				Map.of("referencia", referencia, "valor", valor, "resultado", "APROBADA"));
		assertThat((Integer) JsonPath.read(pago, "$.estadoHttpPortal")).isEqualTo(200);
		assertThat((String) JsonPath.read(pago, "$.respuestaPortal.resultado")).isEqualTo("APLICADA");
		assertThat((Boolean) JsonPath.read(pago, "$.respuestaPortal.duplicada")).isFalse();

		String transaccion = JsonPath.read(pago, "$.transaccionId");
		String reenvio = post("/api/simulador-pasarela/transacciones/" + transaccion + "/reenvios", Map.of());
		assertThat((String) JsonPath.read(reenvio, "$.respuestaPortal.resultado")).isEqualTo("APLICADA");
		assertThat((Boolean) JsonPath.read(reenvio, "$.respuestaPortal.duplicada")).isTrue();

		String final_ = get("/api/solicitudes/" + radicado);
		assertThat((String) JsonPath.read(final_, "$.liquidacion.estado")).isEqualTo("PAGADA");
		List<String> pagos = JsonPath.read(final_, "$.actuaciones[?(@.accion == 'PAGO_CONFIRMADO')].accion");
		assertThat(pagos).hasSize(1);
	}

	private void iniciarSesion(String correo) {
		cliente.get().uri("/api/auth/sesion").retrieve().toBodilessEntity();
		ResponseEntity<String> respuesta = cliente.post()
			.uri("/api/auth/login")
			.header("X-XSRF-TOKEN", tokenCsrf())
			.contentType(MediaType.APPLICATION_JSON)
			.body(Map.of("correo", correo, "contrasena", "Demo2026*"))
			.retrieve()
			.toEntity(String.class);
		assertThat(respuesta.getStatusCode().value()).isEqualTo(200);
	}

	private String radicar() {
		HttpHeaders tipoJson = new HttpHeaders();
		tipoJson.setContentType(MediaType.APPLICATION_JSON);
		HttpHeaders tipoPdf = new HttpHeaders();
		tipoPdf.setContentType(MediaType.APPLICATION_PDF);
		String datos = """
				{"claveIdempotencia":"%s","numeroPredial":"MOSQ-DEMO-0001","tipoModificacion":"REMODELACION",
				"descripcion":"Remodelación de cocina y baño del primer piso.","areaM2":12.75,
				"autorizaTratamientoDatos":true}""".formatted(UUID.randomUUID());
		MultiValueMap<String, Object> partes = new LinkedMultiValueMap<>();
		partes.add("datos", new HttpEntity<>(datos, tipoJson));
		partes.add("anexos", new HttpEntity<>(new ByteArrayResource(PDF) {
			@Override
			public String getFilename() {
				return "planos.pdf";
			}
		}, tipoPdf));
		ResponseEntity<String> respuesta = cliente.post()
			.uri("/api/solicitudes")
			.header("X-XSRF-TOKEN", tokenCsrf())
			.contentType(MediaType.MULTIPART_FORM_DATA)
			.body(partes)
			.retrieve()
			.toEntity(String.class);
		assertThat(respuesta.getStatusCode().value()).as(respuesta.getBody()).isEqualTo(201);
		return JsonPath.read(respuesta.getBody(), "$.radicado");
	}

	private String get(String ruta) {
		ResponseEntity<String> respuesta = cliente.get().uri(ruta).retrieve().toEntity(String.class);
		assertThat(respuesta.getStatusCode().value()).as(respuesta.getBody()).isEqualTo(200);
		return respuesta.getBody();
	}

	private String post(String ruta, Map<String, Object> cuerpo) {
		ResponseEntity<String> respuesta = cliente.post()
			.uri(ruta)
			.header("X-XSRF-TOKEN", tokenCsrf())
			.contentType(MediaType.APPLICATION_JSON)
			.body(cuerpo)
			.retrieve()
			.toEntity(String.class);
		assertThat(respuesta.getStatusCode().value()).as(respuesta.getBody()).isEqualTo(200);
		return respuesta.getBody();
	}

	private String tokenCsrf() {
		return cookies.getCookieStore()
			.getCookies()
			.stream()
			.filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
			.map(HttpCookie::getValue)
			.findFirst()
			.orElseThrow();
	}

}
