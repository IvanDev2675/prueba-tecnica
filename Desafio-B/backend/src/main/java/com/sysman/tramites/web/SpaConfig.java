package com.sysman.tramites.web;

import java.io.IOException;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Entrega la SPA: sirve el archivo estático si existe; las rutas del navegador (sin
 * extensión) reciben index.html para que React Router las resuelva; la API y los archivos
 * inexistentes dan 404.
 */
@Configuration(proxyBeanMethods = false)
class SpaConfig implements WebMvcConfigurer {

	private static final Resource INDICE = new ClassPathResource("static/index.html");

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registro) {
		registro.addResourceHandler("/**")
			.addResourceLocations("classpath:/static/")
			.resourceChain(true)
			.addResolver(new PathResourceResolver() {
				@Override
				protected Resource getResource(String ruta, Resource ubicacion) throws IOException {
					Resource solicitado = ubicacion.createRelative(ruta);
					if (solicitado.exists() && solicitado.isReadable()) {
						return solicitado;
					}
					return esRutaDelNavegador(ruta) && INDICE.exists() ? INDICE : null;
				}
			});
	}

	static boolean esRutaDelNavegador(String ruta) {
		String ultimoSegmento = ruta.substring(ruta.lastIndexOf('/') + 1);
		return !ruta.startsWith("api/") && !ruta.startsWith("actuator/") && !ultimoSegmento.contains(".");
	}

}