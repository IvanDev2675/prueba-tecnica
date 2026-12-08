package com.sysman.tramites.pago;

/** Un reenvío idéntico repite el resultado original con duplicada = true (FR-028). */
public record RespuestaConfirmacion(String transaccionId, ResultadoConfirmacion resultado, boolean duplicada,
		MotivoNovedad motivoNovedad) {
}