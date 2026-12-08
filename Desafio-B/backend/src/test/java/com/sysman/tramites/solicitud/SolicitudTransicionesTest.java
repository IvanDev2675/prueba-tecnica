package com.sysman.tramites.solicitud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.sysman.tramites.comun.ValidacionException;
import com.sysman.tramites.predio.Predio;
import com.sysman.tramites.usuario.Rol;
import com.sysman.tramites.usuario.Usuario;

/** Máquina de estados probada sin base de datos (HT-04). */
class SolicitudTransicionesTest {

	private static final Instant RADICACION = Instant.parse("2026-12-08T15:00:00Z");

	private static final Instant DECISION = Instant.parse("2026-12-09T16:30:00Z");

	private final Usuario ciudadano = new Usuario("ciudadano@demo.test", "Ciudadano", Rol.CIUDADANO, "hash");

	private final Usuario funcionario = new Usuario("funcionario@demo.test", "Funcionario", Rol.FUNCIONARIO, "hash");

	@Test
	void laTablaDeTransicionesEsExactamenteLaEspecificada() {
		Map<EstadoSolicitud, Set<EstadoSolicitud>> permitidas = Map.of(EstadoSolicitud.RADICADA,
				EnumSet.of(EstadoSolicitud.EN_REVISION), EstadoSolicitud.EN_REVISION,
				EnumSet.of(EstadoSolicitud.APROBADA, EstadoSolicitud.RECHAZADA), EstadoSolicitud.APROBADA,
				EnumSet.noneOf(EstadoSolicitud.class), EstadoSolicitud.RECHAZADA,
				EnumSet.noneOf(EstadoSolicitud.class));
		for (EstadoSolicitud origen : EstadoSolicitud.values()) {
			for (EstadoSolicitud destino : EstadoSolicitud.values()) {
				assertThat(origen.permiteTransicionA(destino)).as(origen + " -> " + destino)
					.isEqualTo(permitidas.get(origen).contains(destino));
			}
		}
	}

	@Test
	void radicarDejaRadicadaConActuacionYSinFechaDeRevision() {
		Solicitud solicitud = nueva();
		assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.RADICADA);
		assertThat(solicitud.getFechaRevision()).isNull();
		assertThat(solicitud.getActuaciones()).singleElement().satisfies(actuacion -> {
			assertThat(actuacion.getAccion()).isEqualTo(AccionActuacion.RADICACION);
			assertThat(actuacion.getActorRol()).isEqualTo(ActorRol.CIUDADANO);
			assertThat(actuacion.getEstadoNuevo()).isEqualTo(EstadoSolicitud.RADICADA);
		});
	}

	@Test
	void iniciarRevisionNoRegistraFechaDeRevision() {
		Solicitud solicitud = nueva();
		solicitud.iniciarRevision(funcionario, "  ", DECISION);
		assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.EN_REVISION);
		assertThat(solicitud.getFechaRevision()).isNull();
		assertThat(solicitud.getActuaciones()).last().satisfies(actuacion -> {
			assertThat(actuacion.getAccion()).isEqualTo(AccionActuacion.INICIO_REVISION);
			assertThat(actuacion.getActor()).isSameAs(funcionario);
			assertThat(actuacion.getObservacion()).isNull();
		});
	}

	@Test
	void aprobarRegistraLaFechaDeRevisionConLaDecision() {
		Solicitud solicitud = enRevision();
		solicitud.aprobar(funcionario, "Cumple requisitos", DECISION);
		assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.APROBADA);
		assertThat(solicitud.getFechaRevision()).isEqualTo(DECISION);
		assertThat(solicitud.getMotivoRechazo()).isNull();
	}

	@Test
	void rechazarConMotivoRegistraFechaYMotivo() {
		Solicitud solicitud = enRevision();
		solicitud.rechazar(funcionario, "  Faltan planos firmados  ", DECISION);
		assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.RECHAZADA);
		assertThat(solicitud.getFechaRevision()).isEqualTo(DECISION);
		assertThat(solicitud.getMotivoRechazo()).isEqualTo("Faltan planos firmados");
		assertThat(solicitud.getActuaciones()).last()
			.extracting(Actuacion::getObservacion)
			.isEqualTo("Faltan planos firmados");
	}

	@Test
	void rechazarSinMotivoSuficienteNoCambiaNada() {
		Solicitud solicitud = enRevision();
		int actuaciones = solicitud.getActuaciones().size();
		assertThatThrownBy(() -> solicitud.rechazar(funcionario, "corto", DECISION))
			.isInstanceOf(ValidacionException.class);
		assertThatThrownBy(() -> solicitud.rechazar(funcionario, null, DECISION))
			.isInstanceOf(ValidacionException.class);
		assertThatThrownBy(() -> solicitud.rechazar(funcionario, "x".repeat(501), DECISION))
			.isInstanceOf(ValidacionException.class);
		assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.EN_REVISION);
		assertThat(solicitud.getFechaRevision()).isNull();
		assertThat(solicitud.getActuaciones()).hasSize(actuaciones);
	}

	@Test
	void aprobarORechazarDesdeRadicadaNoEstaPermitido() {
		Solicitud solicitud = nueva();
		assertThatThrownBy(() -> solicitud.aprobar(funcionario, null, DECISION))
			.isInstanceOf(TransicionNoPermitidaException.class);
		assertThatThrownBy(() -> solicitud.rechazar(funcionario, "Motivo suficientemente largo", DECISION))
			.isInstanceOf(TransicionNoPermitidaException.class);
		assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.RADICADA);
		assertThat(solicitud.getActuaciones()).hasSize(1);
	}

	@Test
	void losEstadosFinalesNoAdmitenCambios() {
		Solicitud aprobada = enRevision();
		aprobada.aprobar(funcionario, null, DECISION);
		Solicitud rechazada = enRevision();
		rechazada.rechazar(funcionario, "Motivo suficientemente largo", DECISION);
		for (Solicitud solicitud : new Solicitud[] { aprobada, rechazada }) {
			assertThatThrownBy(() -> solicitud.iniciarRevision(funcionario, null, DECISION))
				.isInstanceOf(TransicionNoPermitidaException.class);
			assertThatThrownBy(() -> solicitud.aprobar(funcionario, null, DECISION))
				.isInstanceOf(TransicionNoPermitidaException.class);
			assertThatThrownBy(() -> solicitud.rechazar(funcionario, "Motivo suficientemente largo", DECISION))
				.isInstanceOf(TransicionNoPermitidaException.class);
		}
	}

	@Test
	void elPagoConfirmadoQuedaEnElHistorialSinCambiarElEstado() {
		Solicitud solicitud = enRevision();
		solicitud.registrarPagoConfirmado("TX-1", DECISION);
		assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.EN_REVISION);
		assertThat(solicitud.getActuaciones()).last().satisfies(actuacion -> {
			assertThat(actuacion.getAccion()).isEqualTo(AccionActuacion.PAGO_CONFIRMADO);
			assertThat(actuacion.getActorRol()).isEqualTo(ActorRol.PASARELA);
			assertThat(actuacion.getActor()).isNull();
		});
	}

	private Solicitud nueva() {
		return Solicitud.radicar("MOS-2026-000001", ciudadano, new Predio("MOSQ-DEMO-0001", "Calle Ficticia"),
				new TipoModificacion("AMPLIACION", "Ampliación"), "Ampliación de una habitación de prueba",
				new BigDecimal("18.50"), UUID.randomUUID(), RADICACION);
	}

	private Solicitud enRevision() {
		Solicitud solicitud = nueva();
		solicitud.iniciarRevision(funcionario, null, RADICACION);
		return solicitud;
	}

}