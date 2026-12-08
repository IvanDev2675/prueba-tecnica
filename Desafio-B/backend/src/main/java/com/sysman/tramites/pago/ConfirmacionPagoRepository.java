package com.sysman.tramites.pago;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfirmacionPagoRepository extends JpaRepository<ConfirmacionPago, Long> {

	List<ConfirmacionPago> findByTransaccionIdOrderByIdAsc(String transaccionId);

}