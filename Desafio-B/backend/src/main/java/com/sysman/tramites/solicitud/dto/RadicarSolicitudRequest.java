package com.sysman.tramites.solicitud.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Formulario de radicación (FR-008). La identidad del ciudadano sale de la sesión, no de
 * aquí.
 */
public record RadicarSolicitudRequest(
		@NotNull(message = "Falta la clave del envío; recargue el formulario.") UUID claveIdempotencia,
		@NotBlank(message = "Indique el predio.") @Size(max = 30,
				message = "El número predial es demasiado largo.") String numeroPredial,
		@NotBlank(message = "Seleccione el tipo de modificación.") String tipoModificacion,
		@NotBlank(message = "Describa la obra.") @Size(min = 20, max = 1000,
				message = "La descripción debe tener entre 20 y 1.000 caracteres.") String descripcion,
		@NotNull(message = "Indique el área a intervenir.") @DecimalMin(value = "0", inclusive = false,
				message = "El área debe ser mayor que 0.") @DecimalMax(value = "10000",
						message = "El área no puede superar 10.000 m².") @Digits(integer = 5, fraction = 2,
								message = "El área admite máximo dos decimales.") BigDecimal areaM2,
		@AssertTrue(message = "Debe autorizar el tratamiento de datos personales.") boolean autorizaTratamientoDatos) {
}