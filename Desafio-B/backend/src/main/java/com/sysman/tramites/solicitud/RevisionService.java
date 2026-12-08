package com.sysman.tramites.solicitud;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sysman.tramites.comun.ConflictoException;
import com.sysman.tramites.comun.RecursoNoEncontradoException;
import com.sysman.tramites.solicitud.dto.SolicitudDetalle;
import com.sysman.tramites.solicitud.dto.TransicionRequest;
import com.sysman.tramites.usuario.Usuario;
import com.sysman.tramites.usuario.UsuarioRepository;

/**
 * Cambios de estado del funcionario (FR-018 a FR-022). La decisión no depende del pago
 * (FR-020).
 */
@Service
public class RevisionService {

	private final SolicitudRepository solicitudes;

	private final UsuarioRepository usuarios;

	private final ConsultaSolicitudService consulta;

	private final Clock reloj;

	RevisionService(SolicitudRepository solicitudes, UsuarioRepository usuarios, ConsultaSolicitudService consulta,
			Clock reloj) {
		this.solicitudes = solicitudes;
		this.usuarios = usuarios;
		this.consulta = consulta;
		this.reloj = reloj;
	}

	@Transactional
	public SolicitudDetalle transicionar(Long funcionarioId, String radicado, TransicionRequest cambio) {
		Solicitud solicitud = solicitudes.findByRadicado(radicado)
			.orElseThrow(() -> new RecursoNoEncontradoException(ConsultaSolicitudService.NO_ENCONTRADA));
		if (solicitud.getEstado() != cambio.estadoEsperado()) {
			throw new ConflictoException("La solicitud cambió de estado", "La solicitud está ahora en estado "
					+ solicitud.getEstado() + ". Recargue para ver el estado actual.");
		}
		Usuario funcionario = usuarios.getReferenceById(funcionarioId);
		Instant ahora = reloj.instant();
		switch (cambio.accion()) {
			case INICIAR_REVISION -> solicitud.iniciarRevision(funcionario, cambio.observacion(), ahora);
			case APROBAR -> solicitud.aprobar(funcionario, cambio.observacion(), ahora);
			case RECHAZAR -> solicitud.rechazar(funcionario, cambio.observacion(), ahora);
		}
		// La solicitud ya está administrada: flush() persiste la nueva actuación y valida
		// la versión.
		// saveAndFlush() haría merge y copiaría vacía la actuación @Immutable.
		solicitudes.flush();
		return consulta.detalle(solicitud, true);
	}

}