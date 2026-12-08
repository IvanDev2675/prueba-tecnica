package com.sysman.tramites.pago;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import com.sysman.tramites.PruebaIntegracion;

/**
 * HT-05 · Historia de usuario 4: confirmación de pago idempotente y novedades de
 * conciliación.
 */
class ConfirmacionPagoIT extends PruebaIntegracion {

	private static final BigDecimal VALOR = new BigDecimal("125000.00");

	@Autowired
	private FirmaPasarela firma;

	@Test
	void unaConfirmacionValidaMarcaLaLiquidacionComoPagada() throws Exception {
		MockHttpSession ana = sesion(ANA);
		String radicado = radicarValida(ana, PREDIO_ANA);
		String transaccion = transaccionNueva();

		confirmar(firmado(mensaje(transaccion, referenciaDe(radicado), VALOR, "APROBADA"))).andExpect(status().isOk())
			.andExpect(jsonPath("$.resultado").value("APLICADA"))
			.andExpect(jsonPath("$.duplicada").value(false));

		mvc.perform(get("/api/solicitudes/" + radicado).session(ana))
			.andExpect(jsonPath("$.liquidacion.estado").value("PAGADA"))
			.andExpect(jsonPath("$.liquidacion.transaccionId").value(transaccion))
			.andExpect(jsonPath("$.liquidacion.puedePagar").value(false))
			.andExpect(jsonPath("$.estado").value("RADICADA"))
			.andExpect(jsonPath("$.actuaciones[1].accion").value("PAGO_CONFIRMADO"))
			.andExpect(jsonPath("$.actuaciones[1].actorRol").value("PASARELA"));
	}

	@Test
	void laMismaConfirmacionRepetidaNoCreaUnSegundoPago() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		String transaccion = transaccionNueva();
		byte[] cuerpo = mensaje(transaccion, referenciaDe(radicado), VALOR, "APROBADA");

		confirmar(firmado(cuerpo)).andExpect(jsonPath("$.resultado").value("APLICADA"));
		confirmar(firmado(cuerpo)).andExpect(status().isOk())
			.andExpect(jsonPath("$.resultado").value("APLICADA"))
			.andExpect(jsonPath("$.duplicada").value(true));

		assertThat(confirmaciones(transaccion, "APLICADA")).isEqualTo(1);
		assertThat(confirmaciones(transaccion, "DUPLICADA")).isEqualTo(1);
		assertThat(pagosConfirmadosDe(radicado)).isEqualTo(1);
	}

	@Test
	void diezConfirmacionesIdenticasSimultaneasAplicanUnSoloPago() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		String transaccion = transaccionNueva();
		Firmado firmado = firmado(mensaje(transaccion, referenciaDe(radicado), VALOR, "APROBADA"));

		List<Callable<Integer>> entregas = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			entregas.add(() -> confirmar(firmado).andReturn().getResponse().getStatus());
		}
		assertThat(enParalelo(entregas)).containsOnly(200);

		assertThat(confirmaciones(transaccion, "APLICADA")).isEqualTo(1);
		assertThat(confirmaciones(transaccion, "DUPLICADA")).isEqualTo(9);
		assertThat(pagosConfirmadosDe(radicado)).isEqualTo(1);
	}

	@Test
	void unaConfirmacionSinFirmaValidaSeRechazaSinRegistrarNada() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		String transaccion = transaccionNueva();
		byte[] cuerpo = mensaje(transaccion, referenciaDe(radicado), VALOR, "APROBADA");

		confirmar(new Firmado(cuerpo, null)).andExpect(status().isUnauthorized());
		confirmar(new Firmado(cuerpo, new FirmaPasarela("secreto-falso").firmar(cuerpo)))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.title").value("Firma inválida"));

		assertThat(contar("select count(*) from confirmacion_pago where transaccion_id = ?", transaccion)).isZero();
		assertThat(estadoLiquidacion(radicado)).isEqualTo("PENDIENTE");
	}

	@Test
	void unaReferenciaInexistenteQuedaComoNovedad() throws Exception {
		confirmar(firmado(mensaje(transaccionNueva(), "PAG-2099-999999", VALOR, "APROBADA")))
			.andExpect(jsonPath("$.resultado").value("NOVEDAD"))
			.andExpect(jsonPath("$.motivoNovedad").value("REFERENCIA_INEXISTENTE"));
	}

	@Test
	void unValorDistintoAlLiquidadoQuedaComoNovedadYNoPaga() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		confirmar(firmado(mensaje(transaccionNueva(), referenciaDe(radicado), new BigDecimal("1000.00"), "APROBADA")))
			.andExpect(jsonPath("$.resultado").value("NOVEDAD"))
			.andExpect(jsonPath("$.motivoNovedad").value("VALOR_DISTINTO"));
		assertThat(estadoLiquidacion(radicado)).isEqualTo("PENDIENTE");
	}

	@Test
	void laMismaTransaccionConOtrosDatosQuedaComoNovedad() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		String transaccion = transaccionNueva();
		confirmar(firmado(mensaje(transaccion, referenciaDe(radicado), VALOR, "APROBADA")))
			.andExpect(jsonPath("$.resultado").value("APLICADA"));
		confirmar(firmado(mensaje(transaccion, referenciaDe(radicado), new BigDecimal("999.00"), "APROBADA")))
			.andExpect(jsonPath("$.resultado").value("NOVEDAD"))
			.andExpect(jsonPath("$.motivoNovedad").value("TRANSACCION_CON_DATOS_DISTINTOS"));
		assertThat(pagosConfirmadosDe(radicado)).isEqualTo(1);
	}

	@Test
	void unSegundoPagoDeLaMismaLiquidacionQuedaComoNovedad() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		String primera = transaccionNueva();
		confirmar(firmado(mensaje(primera, referenciaDe(radicado), VALOR, "APROBADA")))
			.andExpect(jsonPath("$.resultado").value("APLICADA"));
		confirmar(firmado(mensaje(transaccionNueva(), referenciaDe(radicado), VALOR, "APROBADA")))
			.andExpect(jsonPath("$.resultado").value("NOVEDAD"))
			.andExpect(jsonPath("$.motivoNovedad").value("PAGO_ADICIONAL"));
		assertThat(jdbc.queryForObject("""
				select l.transaccion_id from liquidacion l join solicitud s on s.id = l.solicitud_id
				where s.radicado = ?""", String.class, radicado)).isEqualTo(primera);
	}

	@Test
	void elPagoDeUnaSolicitudRechazadaQuedaComoNovedad() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		MockHttpSession laura = sesion(LAURA);
		transicion(laura, radicado, "INICIAR_REVISION", "RADICADA", null).andExpect(status().isOk());
		transicion(laura, radicado, "RECHAZAR", "EN_REVISION", "Faltan los planos firmados.")
			.andExpect(status().isOk());

		confirmar(firmado(mensaje(transaccionNueva(), referenciaDe(radicado), VALOR, "APROBADA")))
			.andExpect(jsonPath("$.resultado").value("NOVEDAD"))
			.andExpect(jsonPath("$.motivoNovedad").value("SOLICITUD_RECHAZADA"));
		assertThat(estadoLiquidacion(radicado)).isEqualTo("PENDIENTE");
	}

	@Test
	void unPagoRechazadoPorLaPasarelaSeRegistraYPermiteReintentar() throws Exception {
		String radicado = radicarValida(sesion(ANA), PREDIO_ANA);
		confirmar(firmado(mensaje(transaccionNueva(), referenciaDe(radicado), VALOR, "RECHAZADA")))
			.andExpect(jsonPath("$.resultado").value("RECHAZO_REGISTRADO"));
		assertThat(estadoLiquidacion(radicado)).isEqualTo("PENDIENTE");

		confirmar(firmado(mensaje(transaccionNueva(), referenciaDe(radicado), VALOR, "APROBADA")))
			.andExpect(jsonPath("$.resultado").value("APLICADA"));
		assertThat(estadoLiquidacion(radicado)).isEqualTo("PAGADA");
	}

	@Test
	void unCuerpoFirmadoPeroMalFormadoResponde400() throws Exception {
		confirmar(firmado("{\"transaccionId\":".getBytes(StandardCharsets.UTF_8))).andExpect(status().isBadRequest());
		confirmar(firmado("{\"transaccionId\":\"TX-1\"}".getBytes(StandardCharsets.UTF_8)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errores").isNotEmpty());
	}

	private record Firmado(byte[] cuerpo, String firma) {
	}

	private Firmado firmado(byte[] cuerpo) {
		return new Firmado(cuerpo, firma.firmar(cuerpo));
	}

	private ResultActions confirmar(Firmado mensaje) throws Exception {
		var peticion = post("/api/pagos/confirmaciones").contentType(MediaType.APPLICATION_JSON)
			.content(mensaje.cuerpo());
		if (mensaje.firma() != null) {
			peticion.header(FirmaPasarela.ENCABEZADO, mensaje.firma());
		}
		return mvc.perform(peticion);
	}

	private byte[] mensaje(String transaccion, String referencia, BigDecimal valor, String resultado) {
		Map<String, Object> datos = new LinkedHashMap<>();
		datos.put("transaccionId", transaccion);
		datos.put("referencia", referencia);
		datos.put("valor", valor);
		datos.put("moneda", "COP");
		datos.put("resultado", resultado);
		datos.put("fechaTransaccion", "2026-12-08T20:10:00Z");
		return json.writeValueAsBytes(datos);
	}

	private static String transaccionNueva() {
		return "TX-PRUEBA-" + UUID.randomUUID();
	}

	private String referenciaDe(String radicado) {
		return jdbc.queryForObject("""
				select l.referencia from liquidacion l join solicitud s on s.id = l.solicitud_id
				where s.radicado = ?""", String.class, radicado);
	}

	private String estadoLiquidacion(String radicado) {
		return jdbc.queryForObject("""
				select l.estado from liquidacion l join solicitud s on s.id = l.solicitud_id
				where s.radicado = ?""", String.class, radicado);
	}

	private int confirmaciones(String transaccion, String resultado) {
		return contar("select count(*) from confirmacion_pago where transaccion_id = ? and resultado_procesamiento = ?",
				transaccion, resultado);
	}

	private int pagosConfirmadosDe(String radicado) {
		return contar("""
				select count(*) from actuacion a join solicitud s on s.id = a.solicitud_id
				where s.radicado = ? and a.accion = 'PAGO_CONFIRMADO'""", radicado);
	}

}