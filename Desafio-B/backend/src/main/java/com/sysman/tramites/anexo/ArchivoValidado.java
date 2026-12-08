package com.sysman.tramites.anexo;

public record ArchivoValidado(String nombre, TipoArchivo tipo, byte[] contenido, String sha256) {
}