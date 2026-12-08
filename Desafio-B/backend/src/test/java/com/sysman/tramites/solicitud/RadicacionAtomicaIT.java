package com.sysman.tramites.solicitud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.sysman.tramites.PruebaIntegracion;
import com.sysman.tramites.anexo.AlmacenamientoAnexos;

/**
 * Caso de borde de la spec: si falla el almacenamiento de un anexo a mitad de la
 * radicación, no queda solicitud, liquidación, anexo ni archivo huérfano, y el ciudadano
 * puede reintentar (FR-010).
 */
class RadicacionAtomicaIT extends PruebaIntegracion {

	@MockitoBean
	private AlmacenamientoAnexos almacenamiento;

	@Test
	void siFallaGuardarUnAnexoNoQuedaNadaYElReintentoFunciona() throws Exception {
		doNothing().doThrow(new UncheckedIOException("Disco lleno (simulado)", new IOException()))
			.when(almacenamiento)
			.guardar(anyString(), any());
		MockHttpSession ana = sesion(ANA);
		Map<String, Object> datos = datosValidos(PREDIO_ANA);
		Object clave = datos.get("claveIdempotencia");

		radicar(ana, datos, pdf("planta.pdf"), pdf("fachada.pdf")).andExpect(status().isInternalServerError());

		assertThat(contar("select count(*) from solicitud where clave_idempotencia = ?::uuid", clave)).isZero();
		assertThat(contar("""
				select count(*) from liquidacion l join solicitud s on s.id = l.solicitud_id
				where s.clave_idempotencia = ?::uuid""", clave)).isZero();
		ArgumentCaptor<String> rutas = ArgumentCaptor.forClass(String.class);
		verify(almacenamiento, times(2)).guardar(rutas.capture(), any());
		List<String> intentadas = rutas.getAllValues();
		verify(almacenamiento).eliminar(intentadas.get(0));
		verify(almacenamiento, never()).eliminar(intentadas.get(1));

		reset(almacenamiento);
		radicar(ana, datos, pdf("planta.pdf"), pdf("fachada.pdf")).andExpect(status().isCreated());
		assertThat(contar("select count(*) from solicitud where clave_idempotencia = ?::uuid", clave)).isEqualTo(1);
	}

}
