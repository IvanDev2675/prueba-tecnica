package com.sysman.tramites.seguridad;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sysman.tramites.comun.NoAutenticadoException;
import com.sysman.tramites.usuario.Rol;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/auth")
class AuthController {

	private final AuthenticationManager autenticacion;

	private final SecurityContextRepository contextos;

	AuthController(AuthenticationManager autenticacion, SecurityContextRepository contextos) {
		this.autenticacion = autenticacion;
		this.contextos = contextos;
	}

	/** Además de informar la sesión, fuerza la emisión de la cookie CSRF para la SPA. */
	@GetMapping("/sesion")
	SesionResponse sesion(CsrfToken csrf, @AuthenticationPrincipal UsuarioAutenticado usuario) {
		csrf.getToken();
		return SesionResponse.de(usuario);
	}

	@PostMapping("/login")
	SesionResponse login(@Valid @RequestBody LoginRequest datos, HttpServletRequest request,
			HttpServletResponse response) {
		Authentication resultado;
		try {
			resultado = autenticacion.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(datos.correo().strip(), datos.contrasena()));
		}
		catch (AuthenticationException e) {
			throw new NoAutenticadoException("Credenciales inválidas", "Correo o contraseña incorrectos.");
		}
		if (request.getSession(false) != null) {
			request.changeSessionId();
		}
		SecurityContext contexto = SecurityContextHolder.createEmptyContext();
		contexto.setAuthentication(resultado);
		SecurityContextHolder.setContext(contexto);
		contextos.saveContext(contexto, request, response);
		return SesionResponse.de((UsuarioAutenticado) resultado.getPrincipal());
	}

	@PostMapping("/logout")
	ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response, Authentication autenticado) {
		new SecurityContextLogoutHandler().logout(request, response, autenticado);
		return ResponseEntity.noContent().build();
	}

	record LoginRequest(@NotBlank(message = "Ingrese su correo.") String correo,
			@NotBlank(message = "Ingrese su contraseña.") String contrasena) {
	}

	record UsuarioSesion(String nombre, String correo, Rol rol) {
	}

	record SesionResponse(boolean autenticado, UsuarioSesion usuario) {

		static SesionResponse de(UsuarioAutenticado usuario) {
			if (usuario == null) {
				return new SesionResponse(false, null);
			}
			return new SesionResponse(true,
					new UsuarioSesion(usuario.getNombre(), usuario.getCorreo(), usuario.getRol()));
		}

	}

}