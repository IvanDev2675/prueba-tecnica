import type {
  AccionActuacion,
  ActorRol,
  EstadoLiquidacion,
  EstadoSolicitud,
  ResultadoConfirmacion,
  ResultadoPasarela,
  Rol,
} from './api/tipos'

const formatoFecha = new Intl.DateTimeFormat('es-CO', {
  dateStyle: 'medium',
  timeStyle: 'short',
  timeZone: 'America/Bogota',
})

// Decimales explícitos: los datos de idioma de Node cambian entre versiones y COP puede salir con o sin centavos.
const formatoDinero = new Intl.NumberFormat('es-CO', {
  style: 'currency',
  currency: 'COP',
  minimumFractionDigits: 0,
  maximumFractionDigits: 0,
})

const formatoNumero = new Intl.NumberFormat('es-CO', { maximumFractionDigits: 2 })

/** Fecha ISO-8601 (UTC) mostrada en hora de Colombia. */
export function formatearFecha(iso: string | null | undefined): string {
  if (!iso) return '—'
  const fecha = new Date(iso)
  if (Number.isNaN(fecha.getTime())) return iso
  return formatoFecha.format(fecha)
}

export function formatearDinero(valor: number): string {
  return formatoDinero.format(valor)
}

export function formatearArea(valor: number): string {
  return `${formatoNumero.format(valor)} m²`
}

export function formatearTamano(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${formatoNumero.format(Math.round(bytes / 102.4) / 10)} KB`
  return `${formatoNumero.format(Math.round(bytes / (1024 * 102.4)) / 10)} MB`
}

export const etiquetaRol: Record<Rol, string> = {
  CIUDADANO: 'Ciudadano',
  FUNCIONARIO: 'Funcionario',
}

export const etiquetaEstado: Record<EstadoSolicitud, string> = {
  RADICADA: 'Radicada',
  EN_REVISION: 'En revisión',
  APROBADA: 'Aprobada',
  RECHAZADA: 'Rechazada',
}

export const etiquetaEstadoPago: Record<EstadoLiquidacion, string> = {
  PENDIENTE: 'Pago pendiente',
  PAGADA: 'Pago verificado',
}

export const etiquetaAccion: Record<AccionActuacion, string> = {
  RADICACION: 'Radicación',
  INICIO_REVISION: 'Inicio de revisión',
  APROBACION: 'Aprobación',
  RECHAZO: 'Rechazo',
  PAGO_CONFIRMADO: 'Pago confirmado',
}

export const etiquetaActorRol: Record<ActorRol, string> = {
  CIUDADANO: 'Ciudadano',
  FUNCIONARIO: 'Funcionario',
  PASARELA: 'Pasarela de pagos',
}

export const etiquetaResultadoPasarela: Record<ResultadoPasarela, string> = {
  APROBADA: 'Aprobada',
  RECHAZADA: 'Rechazada',
}

export const etiquetaResultadoConfirmacion: Record<ResultadoConfirmacion, string> = {
  APLICADA: 'Aplicada (pago registrado)',
  DUPLICADA: 'Duplicada',
  NOVEDAD: 'Novedad para conciliación',
  RECHAZO_REGISTRADO: 'Rechazo registrado',
}
