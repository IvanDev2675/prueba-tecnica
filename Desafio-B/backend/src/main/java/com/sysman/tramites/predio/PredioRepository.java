package com.sysman.tramites.predio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PredioRepository extends JpaRepository<Predio, Long> {

	@Query("select p from Predio p join p.propietarios u where u.id = :usuarioId order by p.numeroPredial")
	List<Predio> buscarDePropietario(@Param("usuarioId") Long usuarioId);

	@Query("select p from Predio p join p.propietarios u where u.id = :usuarioId and p.numeroPredial = :numero")
	Optional<Predio> buscarDePropietarioPorNumero(@Param("usuarioId") Long usuarioId,
			@Param("numero") String numeroPredial);

}