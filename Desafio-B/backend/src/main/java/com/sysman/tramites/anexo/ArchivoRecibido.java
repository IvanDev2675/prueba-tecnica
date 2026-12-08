package com.sysman.tramites.anexo;

/** Archivo tal como llega del formulario, independiente de la tecnología de carga. */
public record ArchivoRecibido(String nombre, byte[] contenido) {
}