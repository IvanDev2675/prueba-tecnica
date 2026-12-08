package com.sysman.tramites.seguridad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Respuestas 401 y 403 en formato RFC 9457, igual que el resto de la API. */
class RespuestasSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException {
		escribir(response, HttpStatus.UNAUTHORIZED, "No autenticado", "Debe iniciar sesión para continuar.");
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) throws IOException {
		if (accessDeniedException instanceof CsrfException) {
			escribir(response, HttpStatus.FORBIDDEN, "Token de seguridad inválido",
					"La página expiró. Recárguela e intente de nuevo.");
			return;
		}
		escribir(response, HttpStatus.FORBIDDEN, "Acceso denegado", "No tiene permiso para esta operación.");
	}

	private static void escribir(HttpServletResponse response, HttpStatus estado, String titulo, String detalle)
			throws IOException {
		response.setStatus(estado.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter()
			.write("{\"type\":\"about:blank\",\"title\":\"%s\",\"status\":%d,\"detail\":\"%s\"}".formatted(titulo,
					estado.value(), detalle));
	}

}