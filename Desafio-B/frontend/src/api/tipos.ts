// Tipos del contrato de la API (specs/001-portal-tramites-mosquera/contracts/api.md).

export type Rol = 'CIUDADANO' | 'FUNCIONARIO'
export type EstadoSolicitud = 'RADICADA' | 'EN_REVISION' | 'APROBADA' | 'RECHAZADA'
export type AccionTransicion = 'INICIAR_REVISION' | 'APROBAR' | 'RECHAZAR'
export type AccionActuacion =
  | 'RADICACION'
  | 'INICIO_REVISION'
  | 'APROBACION'
  | 'RECHAZO'
  | 'PAGO_CONFIRMADO'
export type ActorRol = 'CIUDADANO' | 'FUNCIONARIO' | 'PASARELA'
export type EstadoLiquidacion = 'PENDIENTE' | 'PAGADA'
export type ResultadoPasarela = 'APROBADA' | 'RECHAZADA'
export type ResultadoConfirmacion = 'APLICADA' | 'DUPLICADA' | 'NOVEDAD' | 'RECHAZO_REGISTRADO'

export const ESTADOS_SOLICITUD: readonly EstadoSolicitud[] = [
  'RADICADA',
  'EN_REVISION',
  'APROBADA',
  'RECHAZADA',
]

// Autenticación

export interface Usuario {
  nombre: string
  correo: string
  rol: Rol
}

export interface RespuestaSesion {
  autenticado: boolean
  usuario: Usuario | null
}

export interface PeticionLogin {
  correo: string
  contrasena: string
}

// Catálogos y predios

export interface TipoModificacion {
  codigo: string
  nombre: string
}

export interface Predio {
  numeroPredial: string
  direccion: string
}

// Radicación y consulta

export interface DatosRadicacion {
  claveIdempotencia: string
  numeroPredial: string
  tipoModificacion: string
  descripcion: string
  areaM2: number
  autorizaTratamientoDatos: boolean
}

export interface RespuestaRadicacion {
  radicado: string
  estado: EstadoSolicitud
  fechaRadicacion: string
}

export interface Solicitante {
  nombre: string
  correo: string
}

export interface ResumenSolicitud {
  radicado: string
  numeroPredial: string
  direccionPredio: string
  tipoModificacion: string
  estado: EstadoSolicitud
  estadoPago: EstadoLiquidacion
  fechaRadicacion: string
  solicitante: Solicitante | null
}

export interface Anexo {
  id: string
  nombre: string
  tipoContenido: string
  tamanoBytes: number
}

export interface Actuacion {
  fecha: string
  accion: AccionActuacion
  estadoAnterior: EstadoSolicitud | null
  estadoNuevo: EstadoSolicitud | null
  observacion: string | null
  actorRol: ActorRol
  actorNombre: string | null
}

export interface Liquidacion {
  referencia: string
  valor: number
  moneda: string
  estado: EstadoLiquidacion
  fechaPago: string | null
  transaccionId: string | null
  puedePagar: boolean
}

export interface DetalleSolicitud {
  radicado: string
  estado: EstadoSolicitud
  fechaRadicacion: string
  fechaRevision: string | null
  motivoRechazo: string | null
  tipoModificacion: TipoModificacion
  descripcion: string
  areaM2: number
  predio: Predio
  solicitante: Solicitante | null
  anexos: Anexo[]
  actuaciones: Actuacion[]
  liquidacion: Liquidacion
  version: number
}

// Bandeja del funcionario

export interface PeticionTransicion {
  accion: AccionTransicion
  estadoEsperado: EstadoSolicitud
  observacion: string | null
}

// Pagos y pasarela simulada

export interface RespuestaConfirmacion {
  transaccionId: string
  resultado: ResultadoConfirmacion
  duplicada: boolean
  motivoNovedad: string | null
}

export interface PeticionTransaccionSimulada {
  referencia: string
  valor: number
  resultado: ResultadoPasarela
}

export interface RespuestaSimulador {
  transaccionId: string
  estadoHttpPortal: number
  respuestaPortal: RespuestaConfirmacion | null
}

// Errores (application/problem+json, RFC 9457)

export interface ErrorCampo {
  campo: string
  mensaje: string
}

export interface ProblemaApi {
  type?: string
  title?: string
  status?: number
  detail?: string
  errores?: ErrorCampo[]
}
