package com.sysman.tramites.solicitud.dto;

import java.util.UUID;

public record AnexoDto(UUID id, String nombre, String tipoContenido, long tamanoBytes) {
}