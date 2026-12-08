import type { ErrorCampo } from '../../api/tipos'

export const OPCION_MANUAL = '__manual__'
export const MAX_ANEXOS = 5
export const MAX_BYTES_ANEXO = 5 * 1024 * 1024
export const EXTENSIONES_PERMITIDAS = ['pdf', 'jpg', 'jpeg', 'png'] as const
export const ACCEPT_ANEXOS = '.pdf,.jpg,.jpeg,.png'
export const DESCRIPCION_MIN = 20
export const DESCRIPCION_MAX = 1000
export const AREA_MAX = 10000

export const MENSAJES = {
  predio: 'Seleccione uno de sus predios o escriba el número predial.',
  predioManual: 'Escriba el número predial.',
  tipo: 'Seleccione el tipo de modificación.',
  descripcion: `La descripción debe tener entre ${DESCRIPCION_MIN} y ${DESCRIPCION_MAX} caracteres.`,
  areaVacia: 'Indique el área a intervenir en metros cuadrados.',
  areaRango: 'El área debe ser mayor que 0 y máximo 10.000 m².',
  areaDecimales: 'El área admite máximo dos decimales.',
  sinAnexos: 'Debe adjuntar al menos un soporte.',
  demasiadosAnexos: 'Puede adjuntar máximo 5 soportes.',
  autorizacion: 'Debe autorizar el tratamiento de datos personales.',
} as const

/** Campos del contrato a los que el servidor asocia errores. */
export const CAMPOS_FORMULARIO = [
  'numeroPredial',
  'tipoModificacion',
  'descripcion',
  'areaM2',
  'anexos',
  'autorizaTratamientoDatos',
] as const

export interface FormularioSolicitud {
  predioSeleccionado: string
  predioManual: string
  tipoModificacion: string
  descripcion: string
  area: string
  anexos: File[]
  autoriza: boolean
}

/** Errores por campo del contrato: numeroPredial, descripcion, anexos, `anexos[i]`, etc. */
export type ErroresFormulario = Record<string, string>

export const FORMULARIO_VACIO: FormularioSolicitud = {
  predioSeleccionado: '',
  predioManual: '',
  tipoModificacion: '',
  descripcion: '',
  area: '',
  anexos: [],
  autoriza: false,
}

export function numeroPredialDe(formulario: FormularioSolicitud): string {
  return formulario.predioSeleccionado === OPCION_MANUAL
    ? formulario.predioManual.trim()
    : formulario.predioSeleccionado
}

function extension(nombre: string): string {
  const punto = nombre.lastIndexOf('.')
  return punto < 0 ? '' : nombre.slice(punto + 1).toLowerCase()
}

export function validarAnexo(archivo: File): string | null {
  if (!(EXTENSIONES_PERMITIDAS as readonly string[]).includes(extension(archivo.name))) {
    return `${archivo.name}: tipo no permitido. Use PDF, JPG o PNG.`
  }
  if (archivo.size === 0) return `${archivo.name}: el archivo está vacío.`
  if (archivo.size > MAX_BYTES_ANEXO) return `${archivo.name}: supera el tamaño máximo de 5 MB.`
  return null
}

/** Validación de experiencia de usuario; el servidor vuelve a validar todas las reglas. */
export function validarFormulario(formulario: FormularioSolicitud): ErroresFormulario {
  const errores: ErroresFormulario = {}

  if (!formulario.predioSeleccionado) errores.numeroPredial = MENSAJES.predio
  else if (!numeroPredialDe(formulario)) errores.numeroPredial = MENSAJES.predioManual

  if (!formulario.tipoModificacion) errores.tipoModificacion = MENSAJES.tipo

  const largo = formulario.descripcion.trim().length
  if (largo < DESCRIPCION_MIN || largo > DESCRIPCION_MAX) errores.descripcion = MENSAJES.descripcion

  const area = formulario.area.trim()
  const valorArea = Number(area)
  if (!area) errores.areaM2 = MENSAJES.areaVacia
  else if (!Number.isFinite(valorArea) || valorArea <= 0 || valorArea > AREA_MAX) errores.areaM2 = MENSAJES.areaRango
  else if (!/^\d+(\.\d{1,2})?$/.test(area)) errores.areaM2 = MENSAJES.areaDecimales

  if (formulario.anexos.length === 0) errores.anexos = MENSAJES.sinAnexos
  else if (formulario.anexos.length > MAX_ANEXOS) errores.anexos = MENSAJES.demasiadosAnexos
  formulario.anexos.forEach((archivo, indice) => {
    const error = validarAnexo(archivo)
    if (error) errores[`anexos[${indice}]`] = error
  })

  if (!formulario.autoriza) errores.autorizaTratamientoDatos = MENSAJES.autorizacion

  return errores
}

/** Separa los errores del servidor que corresponden a un campo del formulario de los generales. */
export function clasificarErroresServidor(errores: ErrorCampo[]): {
  porCampo: ErroresFormulario
  generales: string[]
} {
  const porCampo: ErroresFormulario = {}
  const generales: string[] = []
  for (const { campo, mensaje } of errores) {
    const conocido =
      (CAMPOS_FORMULARIO as readonly string[]).includes(campo) || /^anexos\[\d+\]$/.test(campo)
    if (conocido) {
      porCampo[campo] = porCampo[campo] ? `${porCampo[campo]} ${mensaje}` : mensaje
    } else {
      generales.push(mensaje)
    }
  }
  return { porCampo, generales }
}

/** Clave de idempotencia; usa getRandomValues si randomUUID no está disponible (contexto no seguro). */
export function generarClaveIdempotencia(): string {
  if (typeof crypto.randomUUID === 'function') return crypto.randomUUID()
  const bytes = crypto.getRandomValues(new Uint8Array(16))
  bytes[6] = (bytes[6] & 0x0f) | 0x40
  bytes[8] = (bytes[8] & 0x3f) | 0x80
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('')
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`
}
