import type { DetalleSolicitud } from '../api/tipos'

/** Detalle de solicitud ficticio para pruebas, con los campos del contrato. */
export function crearDetalle(cambios: Partial<DetalleSolicitud> = {}): DetalleSolicitud {
  return {
    radicado: 'MOS-2026-000001',
    estado: 'RADICADA',
    fechaRadicacion: '2026-12-08T20:04:05.123Z',
    fechaRevision: null,
    motivoRechazo: null,
    tipoModificacion: { codigo: 'AMPLIACION', nombre: 'Ampliación' },
    descripcion: 'Ampliación de una habitación en el segundo piso.',
    areaM2: 18.5,
    predio: { numeroPredial: 'MOSQ-DEMO-0001', direccion: 'Calle Ficticia 1 # 2-3, Mosquera (demo)' },
    solicitante: { nombre: 'Ana Demo', correo: 'ana.demo@demo.mosquera.test' },
    anexos: [{ id: 'anexo-demo-1', nombre: 'planos.pdf', tipoContenido: 'application/pdf', tamanoBytes: 20480 }],
    actuaciones: [
      {
        fecha: '2026-12-08T20:04:05.123Z',
        accion: 'RADICACION',
        estadoAnterior: null,
        estadoNuevo: 'RADICADA',
        observacion: null,
        actorRol: 'CIUDADANO',
        actorNombre: 'Ana Demo',
      },
    ],
    liquidacion: {
      referencia: 'PAG-2026-000001',
      valor: 125000,
      moneda: 'COP',
      estado: 'PENDIENTE',
      fechaPago: null,
      transaccionId: null,
      puedePagar: true,
    },
    version: 1,
    ...cambios,
  }
}
