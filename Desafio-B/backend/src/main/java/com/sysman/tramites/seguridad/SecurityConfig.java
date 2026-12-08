package com.sysman.tramites.seguridad;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/**
 * Autorización por rol en el servidor (FR-005). La propiedad se valida en cada consulta
 * (FR-004).
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

	static final String WEBHOOK_PAGOS = "/api/pagos/confirmaciones";

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	AuthenticationManager authenticationManager(UserDetailsService usuarios, PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider(usuarios);
		proveedor.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(proveedor);
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	SecurityFilterChain cadenaSeguridad(HttpSecurity http, SecurityContextRepository contextos) throws Exception {
		RespuestasSeguridad respuestas = new RespuestasSeguridad();
		http
			// SPA: el token viaja en la cookie XSRF-TOKEN y vuelve en el encabezado
			// X-XSRF-TOKEN.
			// El webhook se autentica con firma HMAC, no con sesión; por eso queda fuera
			// de CSRF.
			.csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
				.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
				.ignoringRequestMatchers(WEBHOOK_PAGOS))
			.authorizeHttpRequests(auth -> auth.requestMatchers(HttpMethod.GET, "/api/auth/sesion")
				.permitAll()
				.requestMatchers(HttpMethod.POST, "/api/auth/login")
				.permitAll()
				.requestMatchers(HttpMethod.POST, WEBHOOK_PAGOS)
				.permitAll()
				.requestMatchers("/actuator/health/**", "/actuator/health")
				.permitAll()
				.requestMatchers("/api/bandeja/**")
				.hasRole("FUNCIONARIO")
				.requestMatchers("/api/solicitudes/**", "/api/predios/**", "/api/simulador-pasarela/**")
				.hasRole("CIUDADANO")
				.requestMatchers("/api/**", "/actuator/**")
				.authenticated()
				.anyRequest()
				.permitAll())
			.exceptionHandling(errores -> errores.authenticationEntryPoint(respuestas).accessDeniedHandler(respuestas))
			.securityContext(contexto -> contexto.securityContextRepository(contextos))
			.formLogin(AbstractHttpConfigurer::disable)
			.httpBasic(AbstractHttpConfigurer::disable)
			.logout(AbstractHttpConfigurer::disable)
			.headers(encabezados -> encabezados.contentSecurityPolicy(csp -> csp
				.policyDirectives("default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; "
						+ "object-src 'none'; frame-ancestors 'none'; base-uri 'self'")));
		return http.build();
	}

}