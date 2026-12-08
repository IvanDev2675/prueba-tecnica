package com.sysman.tramites.simulador;

import java.math.BigDecimal;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sysman.tramites.pago.ResultadoPasarela;
import com.sysman.tramites.simulador.SimuladorPasarelaService.SimulacionPago;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Solo existe en el ambiente de demostración (portal.pasarela-simulada.habilitada=true).
 */
@RestController
@RequestMapping("/api/simulador-pasarela/transacciones")
@ConditionalOnBooleanProperty(name = "portal.pasarela-simulada.habilitada")
class SimuladorPasarelaController {

	private final SimuladorPasarelaService simulador;

	SimuladorPasarelaController(SimuladorPasarelaService simulador) {
		this.simulador = simulador;
	}

	@PostMapping
	SimulacionPago crear(@Valid @RequestBody SimularPagoRequest datos) {
		return simulador.crear(datos.referencia(), datos.valor(), datos.resultado());
	}

	@PostMapping("/{transaccionId}/reenvios")
	SimulacionPago reenviar(@PathVariable String transaccionId) {
		return simulador.reenviar(transaccionId);
	}

	record SimularPagoRequest(@NotBlank String referencia, @NotNull @Positive BigDecimal valor,
			@NotNull ResultadoPasarela resultado) {
	}

}