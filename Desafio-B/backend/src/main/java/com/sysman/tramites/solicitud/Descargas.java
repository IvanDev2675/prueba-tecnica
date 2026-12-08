package com.sysman.tramites.solicitud;

import java.nio.charset.StandardCharsets;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

final class Descargas {

	private Descargas() {
	}

	static ResponseEntity<byte[]> respuesta(ArchivoDescarga archivo) {
		return ResponseEntity.ok()
			.header(HttpHeaders.CONTENT_DISPOSITION,
					ContentDisposition.attachment()
						.filename(archivo.nombre(), StandardCharsets.UTF_8)
						.build()
						.toString())
			.cacheControl(CacheControl.noStore())
			.contentType(MediaType.parseMediaType(archivo.tipoContenido()))
			.body(archivo.contenido());
	}

}