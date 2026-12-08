package com.sysman.tramites.anexo;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.springframework.stereotype.Component;

import com.sysman.tramites.comun.PortalProperties;

@Component
class AlmacenamientoLocal implements AlmacenamientoAnexos {

	private final Path base;

	AlmacenamientoLocal(PortalProperties propiedades) {
		this.base = Path.of(propiedades.anexos().directorio()).toAbsolutePath().normalize();
	}

	@Override
	public void guardar(String ruta, byte[] contenido) {
		Path destino = resolver(ruta);
		try {
			Files.createDirectories(destino.getParent());
			Files.write(destino, contenido, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
		}
		catch (IOException e) {
			throw new UncheckedIOException("No se pudo guardar el anexo", e);
		}
	}

	@Override
	public byte[] leer(String ruta) {
		try {
			return Files.readAllBytes(resolver(ruta));
		}
		catch (IOException e) {
			throw new UncheckedIOException("No se pudo leer el anexo", e);
		}
	}

	@Override
	public void eliminar(String ruta) {
		try {
			Files.deleteIfExists(resolver(ruta));
		}
		catch (IOException e) {
			throw new UncheckedIOException("No se pudo eliminar el anexo", e);
		}
	}

	private Path resolver(String ruta) {
		Path destino = base.resolve(ruta).normalize();
		if (!destino.startsWith(base)) {
			throw new IllegalArgumentException("Ruta fuera del almacenamiento de anexos");
		}
		return destino;
	}

}