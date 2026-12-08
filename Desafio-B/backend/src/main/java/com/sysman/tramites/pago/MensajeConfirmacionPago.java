package com.sysman.tramites.pago;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Notificación que envía la pasarela al webhook del portal. */
public record MensajeConfirmacionPago(@NotBlank @Size(max = 64) String transaccionId,
		@NotBlank @Size(max = 30) String referencia,
		@NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal valor,
		@NotBlank @Size(min = 3, max = 3) String moneda, @NotNull ResultadoPasarela resultado,
		@NotNull Instant fechaTransaccion) {
}