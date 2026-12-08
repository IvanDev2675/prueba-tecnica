package com.sysman.tramites.anexo;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public enum TipoArchivo {

	PDF("application/pdf", Set.of("pdf")), JPEG("image/jpeg", Set.of("jpg", "jpeg")), PNG("image/png", Set.of("png"));

	private final String tipoContenido;

	private final Set<String> extensiones;

	TipoArchivo(String tipoContenido, Set<String> extensiones) {
		this.tipoContenido = tipoContenido;
		this.extensiones = extensiones;
	}

	public String tipoContenido() {
		return tipoContenido;
	}

	public static Optional<TipoArchivo> porExtension(String nombreArchivo) {
		int punto = nombreArchivo.lastIndexOf('.');
		if (punto < 0 || punto == nombreArchivo.length() - 1) {
			return Optional.empty();
		}
		String extension = nombreArchivo.substring(punto + 1).toLowerCase(Locale.ROOT);
		for (TipoArchivo tipo : values()) {
			if (tipo.extensiones.contains(extension)) {
				return Optional.of(tipo);
			}
		}
		return Optional.empty();
	}

}