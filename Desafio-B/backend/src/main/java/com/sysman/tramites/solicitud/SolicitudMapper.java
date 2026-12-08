package com.sysman.tramites.solicitud;

import java.util.List;

import com.sysman.tramites.predio.PredioResponse;
import com.sysman.tramites.solicitud.dto.ActuacionDto;
import com.sysman.tramites.solicitud.dto.AnexoDto;
import com.sysman.tramites.solicitud.dto.LiquidacionDto;
import com.sysman.tramites.solicitud.dto.SolicitanteDto;
import com.sysman.tramites.solicitud.dto.SolicitudDetalle;
import com.sysman.tramites.solicitud.dto.SolicitudResumen;
import com.sysman.tramites.solicitud.dto.TipoModificacionDto;

/** El ciudadano no ve datos del solicitante ni nombres de funcionarios (FR-024). */
final class SolicitudMapper {

	private SolicitudMapper() {
	}

	static SolicitudResumen resumen(Solicitud solicitud, Liquidacion liquidacion, boolean vistaFuncionario) {
		return new SolicitudResumen(solicitud.getRadicado(), solicitud.getPredio().getNumeroPredial(),
				solicitud.getPredio().getDireccion(), solicitud.getTipoModificacion().getNombre(),
				solicitud.getEstado(), liquidacion.getEstado(), solicitud.getFechaRadicacion(),
				vistaFuncionario ? solicitante(solicitud) : null);
	}

	static SolicitudDetalle detalle(Solicitud solicitud, Liquidacion liquidacion, boolean vistaFuncionario) {
		List<AnexoDto> anexos = solicitud.getAnexos()
			.stream()
			.map(anexo -> new AnexoDto(anexo.getId(), anexo.getNombreOriginal(), anexo.getTipoContenido(),
					anexo.getTamanoBytes()))
			.toList();
		List<ActuacionDto> actuaciones = solicitud.getActuaciones()
			.stream()
			.map(actuacion -> new ActuacionDto(actuacion.getFecha(), actuacion.getAccion(),
					actuacion.getEstadoAnterior(), actuacion.getEstadoNuevo(), actuacion.getObservacion(),
					actuacion.getActorRol(),
					vistaFuncionario && actuacion.getActor() != null ? actuacion.getActor().getNombre() : null))
			.toList();
		LiquidacionDto pago = new LiquidacionDto(liquidacion.getReferencia(), liquidacion.getValor(),
				liquidacion.getMoneda(), liquidacion.getEstado(), liquidacion.getFechaPago(),
				liquidacion.getTransaccionId(), liquidacion.admitePago());
		return new SolicitudDetalle(solicitud.getRadicado(), solicitud.getEstado(), solicitud.getFechaRadicacion(),
				solicitud.getFechaRevision(), solicitud.getMotivoRechazo(),
				TipoModificacionDto.de(solicitud.getTipoModificacion()), solicitud.getDescripcion(),
				solicitud.getAreaM2(), PredioResponse.de(solicitud.getPredio()),
				vistaFuncionario ? solicitante(solicitud) : null, anexos, actuaciones, pago,
				solicitud.getVersion() == null ? 0 : solicitud.getVersion());
	}

	private static SolicitanteDto solicitante(Solicitud solicitud) {
		return new SolicitanteDto(solicitud.getCiudadano().getNombre(), solicitud.getCiudadano().getCorreo());
	}

}