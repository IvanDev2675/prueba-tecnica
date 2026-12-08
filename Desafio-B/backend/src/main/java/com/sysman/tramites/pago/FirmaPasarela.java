package com.sysman.tramites.pago;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.sysman.tramites.comun.PortalProperties;

/**
 * Firma HMAC-SHA256 del cuerpo exacto: autentica a la pasarela sin sesión (D9, FR-027).
 */
@Component
public class FirmaPasarela {

	public static final String ENCABEZADO = "X-Firma-Pasarela";

	private static final String PREFIJO = "sha256=";

	private static final String ALGORITMO = "HmacSHA256";

	private final SecretKeySpec clave;

	@Autowired
	public FirmaPasarela(PortalProperties propiedades) {
		this(propiedades.pasarela().secreto());
	}

	FirmaPasarela(String secreto) {
		if (secreto == null || secreto.isBlank()) {
			throw new IllegalStateException("Falta portal.pasarela.secreto");
		}
		this.clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), ALGORITMO);
	}

	public String firmar(byte[] cuerpo) {
		return PREFIJO + HexFormat.of().formatHex(hmac(cuerpo));
	}

	public boolean esValida(byte[] cuerpo, String encabezado) {
		if (cuerpo == null || encabezado == null || !encabezado.startsWith(PREFIJO)) {
			return false;
		}
		byte[] recibida;
		try {
			recibida = HexFormat.of().parseHex(encabezado.substring(PREFIJO.length()));
		}
		catch (IllegalArgumentException e) {
			return false;
		}
		return MessageDigest.isEqual(hmac(cuerpo), recibida);
	}

	private byte[] hmac(byte[] cuerpo) {
		try {
			Mac mac = Mac.getInstance(ALGORITMO);
			mac.init(clave);
			return mac.doFinal(cuerpo);
		}
		catch (NoSuchAlgorithmException | InvalidKeyException e) {
			throw new IllegalStateException("No se pudo calcular la firma", e);
		}
	}

}