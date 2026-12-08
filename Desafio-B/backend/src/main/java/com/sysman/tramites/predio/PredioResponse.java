package com.sysman.tramites.predio;

public record PredioResponse(String numeroPredial, String direccion) {

	public static PredioResponse de(Predio predio) {
		return new PredioResponse(predio.getNumeroPredial(), predio.getDireccion());
	}

}