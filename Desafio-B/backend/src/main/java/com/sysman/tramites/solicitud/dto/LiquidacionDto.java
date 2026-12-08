package com.sysman.tramites.solicitud.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.sysman.tramites.solicitud.EstadoLiquidacion;

public record LiquidacionDto(String referencia, BigDecimal valor, String moneda, EstadoLiquidacion estado,
		Instant fechaPago, String transaccionId, boolean puedePagar) {
}