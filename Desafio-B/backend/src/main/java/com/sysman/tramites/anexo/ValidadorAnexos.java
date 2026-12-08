package com.sysman.tramites.anexo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.sysman.tramites.comun.ErrorCampo;
import com.sysman.tramites.comun.Huellas;
import com.sysman.tramites.comun.ValidacionException;

/** Regla del anexo obligatorio y de sus formatos (FR-009). */
@Component
public class ValidadorAnexos {

	public static final int MAXIMO_ARCHIVOS = 5;

	public static final long MAXIMO_BYTES_ARCHIVO = 5L * 1024 * 1024;

	public static final long MAXIMO_BYTES_TOTAL = 25L * 1024 * 1024;

	private static final int LARGO_MAXIMO_NOMBRE = 255;

	public List<ArchivoValidado> validar(List<ArchivoRecibido> archivos) {
		if (archivos == null || archivos.isEmpty()) {
			throw new ValidacionException("anexos", "Debe adjuntar al menos un soporte.");
		}
		if (archivos.size() > MAXIMO_ARCHIVOS) {
			throw new ValidacionException("anexos", "Puede adjuntar máximo 5 soportes.");
		}
		List<ErrorCampo> errores = new ArrayList<>();
		List<ArchivoValidado> validos = new ArrayList<>();
		long total = 0;
		for (int i = 0; i < archivos.size(); i++) {
			ArchivoRecibido archivo = archivos.get(i);
			String nombre = sanearNombre(archivo.nombre());
			String campo = "anexos[" + i + "]";
			byte[] contenido = archivo.contenido() == null ? new byte[0] : archivo.contenido();
			total += contenido.length;
			Optional<String> error = validarArchivo(nombre, contenido);
			if (error.isPresent()) {
				errores.add(new ErrorCampo(campo, error.get()));
				continue;
			}
			TipoArchivo tipo = DetectorTipoArchivo.detectar(contenido).orElseThrow();
			validos.add(new ArchivoValidado(nombre, tipo, contenido, Huellas.sha256Hex(contenido)));
		}
		if (total > MAXIMO_BYTES_TOTAL) {
			errores.add(new ErrorCampo("anexos", "Los soportes superan 25 MB en total."));
		}
		if (!errores.isEmpty()) {
			throw new ValidacionException(errores);
		}
		return validos;
	}

	private static Optional<String> validarArchivo(String nombre, byte[] contenido) {
		if (contenido.length == 0) {
			return Optional.of(nombre + ": el archivo está vacío.");
		}
		if (contenido.length > MAXIMO_BYTES_ARCHIVO) {
			return Optional.of(nombre + ": supera el tamaño máximo de 5 MB.");
		}
		Optional<TipoArchivo> porExtension = TipoArchivo.porExtension(nombre);
		if (porExtension.isEmpty()) {
			return Optional.of(nombre + ": tipo no permitido. Use PDF, JPG o PNG.");
		}
		Optional<TipoArchivo> porContenido = DetectorTipoArchivo.detectar(contenido);
		if (porContenido.isEmpty() || porContenido.get() != porExtension.get()) {
			return Optional
				.of(nombre + ": el contenido no corresponde a un archivo " + porExtension.get().name() + " válido.");
		}
		return Optional.empty();
	}

	/**
	 * Quita rutas y caracteres de control; el nombre nunca se usa para guardar el
	 * archivo.
	 */
	static String sanearNombre(String original) {
		String nombre = original == null ? "" : original;
		int separador = Math.max(nombre.lastIndexOf('/'), nombre.lastIndexOf('\\'));
		nombre = nombre.substring(separador + 1);
		nombre = nombre.replaceAll("[\\p{Cntrl}]", "").replaceAll("[^\\p{L}\\p{N} ._()\\-]", "_").strip();
		if (nombre.isEmpty() || nombre.chars().allMatch(c -> c == '.')) {
			nombre = "anexo";
		}
		return nombre.length() > LARGO_MAXIMO_NOMBRE ? nombre.substring(nombre.length() - LARGO_MAXIMO_NOMBRE) : nombre;
	}

}