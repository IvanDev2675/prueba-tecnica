package com.sysman.tramites.solicitud;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.sysman.tramites.anexo.AlmacenamientoAnexos;
import com.sysman.tramites.anexo.ArchivoRecibido;
import com.sysman.tramites.anexo.ArchivoValidado;
import com.sysman.tramites.anexo.ValidadorAnexos;
import com.sysman.tramites.comun.ErrorCampo;
import com.sysman.tramites.comun.PortalProperties;
import com.sysman.tramites.comun.ValidacionException;
import com.sysman.tramites.predio.Predio;
import com.sysman.tramites.predio.PredioRepository;
import com.sysman.tramites.solicitud.dto.RadicarSolicitudRequest;
import com.sysman.tramites.usuario.UsuarioRepository;

/**
 * Radicación como operación completa o nula (FR-010): solicitud, anexos, actuación y
 * liquidación se guardan juntos; si la transacción se revierte, los archivos escritos se
 * eliminan.
 */
@Service
public class RadicacionService {

	private static final Logger log = LoggerFactory.getLogger(RadicacionService.class);

	static final String PREDIO_NO_ASOCIADO = "El predio indicado no está asociado a su cuenta.";

	private final SolicitudRepository solicitudes;

	private final LiquidacionRepository liquidaciones;

	private final PredioRepository predios;

	private final TipoModificacionRepository tipos;

	private final UsuarioRepository usuarios;

	private final ValidadorAnexos validador;

	private final AlmacenamientoAnexos almacenamiento;

	private final GeneradorRadicado generador;

	private final PortalProperties propiedades;

	private final Clock reloj;

	RadicacionService(SolicitudRepository solicitudes, LiquidacionRepository liquidaciones, PredioRepository predios,
			TipoModificacionRepository tipos, UsuarioRepository usuarios, ValidadorAnexos validador,
			AlmacenamientoAnexos almacenamiento, GeneradorRadicado generador, PortalProperties propiedades,
			Clock reloj) {
		this.solicitudes = solicitudes;
		this.liquidaciones = liquidaciones;
		this.predios = predios;
		this.tipos = tipos;
		this.usuarios = usuarios;
		this.validador = validador;
		this.almacenamiento = almacenamiento;
		this.generador = generador;
		this.propiedades = propiedades;
		this.reloj = reloj;
	}

	@Transactional
	public ResultadoRadicacion radicar(Long ciudadanoId, RadicarSolicitudRequest datos,
			List<ArchivoRecibido> archivos) {
		Optional<Solicitud> existente = solicitudes.findByCiudadanoIdAndClaveIdempotencia(ciudadanoId,
				datos.claveIdempotencia());
		if (existente.isPresent()) {
			return new ResultadoRadicacion(existente.get(), false);
		}

		List<ErrorCampo> errores = new ArrayList<>();
		List<ArchivoValidado> validados = List.of();
		try {
			validados = validador.validar(archivos);
		}
		catch (ValidacionException e) {
			errores.addAll(e.getErrores());
		}
		Optional<Predio> predio = predios.buscarDePropietarioPorNumero(ciudadanoId, datos.numeroPredial().strip());
		if (predio.isEmpty()) {
			errores.add(new ErrorCampo("numeroPredial", PREDIO_NO_ASOCIADO));
		}
		Optional<TipoModificacion> tipo = tipos.findById(datos.tipoModificacion()).filter(TipoModificacion::isActivo);
		if (tipo.isEmpty()) {
			errores.add(new ErrorCampo("tipoModificacion", "Seleccione un tipo de modificación válido."));
		}
		if (!errores.isEmpty()) {
			throw new ValidacionException(errores);
		}

		Instant ahora = reloj.instant();
		String radicado = generador.siguiente(ahora);
		Solicitud solicitud = Solicitud.radicar(radicado, usuarios.getReferenceById(ciudadanoId), predio.get(),
				tipo.get(), datos.descripcion(), datos.areaM2(), datos.claveIdempotencia(), ahora);
		List<Map.Entry<String, byte[]>> porGuardar = new ArrayList<>();
		for (ArchivoValidado archivo : validados) {
			UUID id = UUID.randomUUID();
			String ruta = radicado + "/" + id;
			solicitud.adjuntar(id, archivo.nombre(), archivo.tipo().tipoContenido(), archivo.contenido().length,
					archivo.sha256(), ruta, ahora);
			porGuardar.add(Map.entry(ruta, archivo.contenido()));
		}
		solicitudes.saveAndFlush(solicitud);
		liquidaciones.save(new Liquidacion(solicitud, GeneradorRadicado.referenciaDePago(radicado),
				propiedades.liquidacion().valor(), propiedades.liquidacion().moneda(), ahora));
		guardarArchivos(porGuardar);
		return new ResultadoRadicacion(solicitud, true);
	}

	@Transactional(readOnly = true)
	public Optional<Solicitud> buscarPorClave(Long ciudadanoId, UUID claveIdempotencia) {
		return solicitudes.findByCiudadanoIdAndClaveIdempotencia(ciudadanoId, claveIdempotencia);
	}

	private void guardarArchivos(List<Map.Entry<String, byte[]>> archivos) {
		List<String> guardados = new ArrayList<>();
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int estado) {
				if (estado != STATUS_COMMITTED) {
					guardados.forEach(RadicacionService.this::eliminarSinFallar);
				}
			}
		});
		for (Map.Entry<String, byte[]> archivo : archivos) {
			almacenamiento.guardar(archivo.getKey(), archivo.getValue());
			guardados.add(archivo.getKey());
		}
	}

	private void eliminarSinFallar(String ruta) {
		try {
			almacenamiento.eliminar(ruta);
		}
		catch (RuntimeException e) {
			log.warn("No se pudo eliminar el anexo huérfano {}", ruta, e);
		}
	}

}