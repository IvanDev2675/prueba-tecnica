package com.sysman.tramites.anexo;

/**
 * Almacenamiento privado de anexos. Implementaciones: sistema de archivos local
 * (prototipo) y Azure Blob Storage (producción, D14).
 */
public interface AlmacenamientoAnexos {

	void guardar(String ruta, byte[] contenido);

	byte[] leer(String ruta);

	void eliminar(String ruta);

}