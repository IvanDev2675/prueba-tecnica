package com.sysman.tramites.solicitud;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoModificacionRepository extends JpaRepository<TipoModificacion, String> {

	List<TipoModificacion> findByActivoTrueOrderByNombre();

}