package com.sysman.tramites.solicitud;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sysman.tramites.anexo.AlmacenamientoAnexos;
import com.sysman.tramites.comun.RecursoNoEncontradoException;
import com.sysman.tramites.solicitud.dto.SolicitudDetalle;
import com.sysman.tramites.solicitud.dto.SolicitudResumen;

/**
 * Consultas del ciudadano y del funcionario. Para el ciudadano, toda búsqueda filtra por
 * el dueño: una solicitud ajena responde igual que una inexistente (FR-004).
 */
@Service
@Transactional(readOnly = true)
public class ConsultaSolicitudService {

	static final String NO_ENCONTRADA_CIUDADANO = "No encontramos una solicitud con ese radicado en su cuenta.";

	static final String NO_ENCONTRADA = "No existe una solicitud con ese radicado.";

	private final SolicitudRepository solicitudes;

	private final LiquidacionRepository liquidaciones;

	private final AlmacenamientoAnexos almacenamiento;

	ConsultaSolicitudService(SolicitudRepository solicitudes, LiquidacionRepository liquidaciones,
			AlmacenamientoAnexos almacenamiento) {
		this.solicitudes = solicitudes;
		this.liquidaciones = liquidaciones;
		this.almacenamiento = almacenamiento;
	}

	public List<SolicitudResumen> listarPropias(Long ciudadanoId, String radicado) {
		List<Solicitud> lista = radicado == null || radicado.isBlank()
				? solicitudes.findByCiudadanoIdOrderByFechaRadicacionDescIdDesc(ciudadanoId)
				: solicitudes.findByCiudadanoIdAndRadicado(ciudadanoId, radicado.strip().toUpperCase(Locale.ROOT));
		return resumir(lista, false);
	}

	public SolicitudDetalle detallePropio(Long ciudadanoId, String radicado) {
		return detalle(propia(ciudadanoId, radicado), false);
	}

	public ArchivoDescarga anexoPropio(Long ciudadanoId, String radicado, UUID anexoId) {
		return descargar(propia(ciudadanoId, radicado), anexoId, NO_ENCONTRADA_CIUDADANO);
	}

	public List<SolicitudResumen> listarBandeja(EstadoSolicitud estado) {
		List<Solicitud> lista = estado == null ? solicitudes.findAllByOrderByFechaRadicacionAscIdAsc()
				: solicitudes.findByEstadoOrderByFechaRadicacionAscIdAsc(estado);
		return resumir(lista, true);
	}

	public SolicitudDetalle detalleBandeja(String radicado) {
		return detalle(cualquiera(radicado), true);
	}

	public ArchivoDescarga anexoBandeja(String radicado, UUID anexoId) {
		return descargar(cualquiera(radicado), anexoId, NO_ENCONTRADA);
	}

	SolicitudDetalle detalle(Solicitud solicitud, boolean vistaFuncionario) {
		Liquidacion liquidacion = liquidaciones.findBySolicitudId(solicitud.getId())
			.orElseThrow(() -> new IllegalStateException("Solicitud sin liquidación: " + solicitud.getRadicado()));
		return SolicitudMapper.detalle(solicitud, liquidacion, vistaFuncionario);
	}

	private List<SolicitudResumen> resumir(List<Solicitud> lista, boolean vistaFuncionario) {
		Map<Long, Liquidacion> porSolicitud = liquidaciones
			.findBySolicitudIdIn(lista.stream().map(Solicitud::getId).toList())
			.stream()
			.collect(Collectors.toMap(liquidacion -> liquidacion.getSolicitud().getId(), Function.identity()));
		return lista.stream()
			.map(solicitud -> SolicitudMapper.resumen(solicitud, porSolicitud.get(solicitud.getId()), vistaFuncionario))
			.toList();
	}

	private Solicitud propia(Long ciudadanoId, String radicado) {
		return solicitudes.findByRadicadoAndCiudadanoId(radicado, ciudadanoId)
			.orElseThrow(() -> new RecursoNoEncontradoException(NO_ENCONTRADA_CIUDADANO));
	}

	private Solicitud cualquiera(String radicado) {
		return solicitudes.findByRadicado(radicado).orElseThrow(() -> new RecursoNoEncontradoException(NO_ENCONTRADA));
	}

	private ArchivoDescarga descargar(Solicitud solicitud, UUID anexoId, String mensajeNoEncontrado) {
		Anexo anexo = solicitud.anexo(anexoId).orElseThrow(() -> new RecursoNoEncontradoException(mensajeNoEncontrado));
		return new ArchivoDescarga(anexo.getNombreOriginal(), anexo.getTipoContenido(),
				almacenamiento.leer(anexo.getRutaAlmacenamiento()));
	}

}