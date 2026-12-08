package com.sysman.tramites.anexo;

import java.util.Optional;

/** Identifica el tipo real por la firma del contenido, no por la extensión (D5). */
public final class DetectorTipoArchivo {

	private static final byte[] FIRMA_PDF = { '%', 'P', 'D', 'F', '-' };

	private static final byte[] FIRMA_PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A };

	private static final byte[] FIRMA_JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };

	private DetectorTipoArchivo() {
	}

	public static Optional<TipoArchivo> detectar(byte[] contenido) {
		if (empiezaCon(contenido, FIRMA_PDF)) {
			return Optional.of(TipoArchivo.PDF);
		}
		if (empiezaCon(contenido, FIRMA_PNG)) {
			return Optional.of(TipoArchivo.PNG);
		}
		if (empiezaCon(contenido, FIRMA_JPEG)) {
			return Optional.of(TipoArchivo.JPEG);
		}
		return Optional.empty();
	}

	private static boolean empiezaCon(byte[] contenido, byte[] firma) {
		if (contenido == null || contenido.length < firma.length) {
			return false;
		}
		for (int i = 0; i < firma.length; i++) {
			if (contenido[i] != firma[i]) {
				return false;
			}
		}
		return true;
	}

}