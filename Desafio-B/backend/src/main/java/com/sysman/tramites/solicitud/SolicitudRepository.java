package com.sysman.tramites.solicitud;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

	Optional<Solicitud> findByCiudadanoIdAndClaveIdempotencia(Long ciudadanoId, UUID claveIdempotencia);

	Optional<Solicitud> findByRadicadoAndCiudadanoId(String radicado, Long ciudadanoId);

	Optional<Solicitud> findByRadicado(String radicado);

	@EntityGraph(attributePaths = { "predio", "tipoModificacion" })
	List<Solicitud> findByCiudadanoIdOrderByFechaRadicacionDescIdDesc(Long ciudadanoId);

	@EntityGraph(attributePaths = { "predio", "tipoModificacion" })
	List<Solicitud> findByCiudadanoIdAndRadicado(Long ciudadanoId, String radicado);

	@EntityGraph(attributePaths = { "predio", "tipoModificacion", "ciudadano" })
	List<Solicitud> findAllByOrderByFechaRadicacionAscIdAsc();

	@EntityGraph(attributePaths = { "predio", "tipoModificacion", "ciudadano" })
	List<Solicitud> findByEstadoOrderByFechaRadicacionAscIdAsc(EstadoSolicitud estado);

	@Query(value = "select nextval('radicado_seq')", nativeQuery = true)
	long siguienteConsecutivoRadicado();

}