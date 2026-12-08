package com.sysman.tramites.solicitud;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

public interface LiquidacionRepository extends JpaRepository<Liquidacion, Long> {

	Optional<Liquidacion> findBySolicitudId(Long solicitudId);

	List<Liquidacion> findBySolicitudIdIn(Collection<Long> solicitudIds);

	/**
	 * SELECT ... FOR UPDATE: serializa las confirmaciones de una misma liquidación (D9).
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Liquidacion> findByReferencia(String referencia);

}