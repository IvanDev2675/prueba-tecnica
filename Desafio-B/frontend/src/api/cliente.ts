import type { ErrorCampo, ProblemaApi } from './tipos'

const COOKIE_CSRF = 'XSRF-TOKEN'
const ENCABEZADO_CSRF = 'X-XSRF-TOKEN'
const RUTA_SESION = '/api/auth/sesion'

export class ApiError extends Error {
  readonly status: number
  readonly title: string
  readonly detail: string
  readonly errores: ErrorCampo[]

  constructor(status: number, title: string, detail: string, errores: ErrorCampo[] = []) {
    super(detail || title)
    this.name = 'ApiError'
    this.status = status
    this.title = title
    this.detail = detail
    this.errores = errores
  }
}

type ManejadorNoAutenticado = () => void

let manejadorNoAutenticado: ManejadorNoAutenticado | null = null

/** Registra la función que se ejecuta cuando la API responde 401 fuera de /api/auth/*. */
export function registrarManejadorNoAutenticado(manejador: ManejadorNoAutenticado | null): void {
  manejadorNoAutenticado = manejador
}

export function leerCookie(nombre: string): string | null {
  if (typeof document === 'undefined' || !document.cookie) return null
  for (const parte of document.cookie.split(';')) {
    const separador = parte.indexOf('=')
    if (separador < 0) continue
    if (parte.slice(0, separador).trim() === nombre) {
      return decodeURIComponent(parte.slice(separador + 1).trim())
    }
  }
  return null
}

export type MetodoHttp = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

export interface OpcionesPeticion {
  metodo?: MetodoHttp
  /** Objeto que se envía como JSON, o FormData para multipart. */
  cuerpo?: unknown
  senal?: AbortSignal
}

const TITULOS_POR_ESTADO: Record<number, string> = {
  400: 'Datos inválidos',
  401: 'No autenticado',
  403: 'Acceso denegado',
  404: 'No encontrado',
  409: 'Conflicto',
  413: 'Archivos demasiado grandes',
}

function esObjeto(valor: unknown): valor is Record<string, unknown> {
  return typeof valor === 'object' && valor !== null
}

function aErrores(valor: unknown): ErrorCampo[] {
  if (!Array.isArray(valor)) return []
  return valor.flatMap((item: unknown) => {
    if (esObjeto(item) && typeof item.mensaje === 'string') {
      return [{ campo: typeof item.campo === 'string' ? item.campo : '', mensaje: item.mensaje }]
    }
    return []
  })
}

async function leerProblema(respuesta: Response): Promise<ProblemaApi> {
  const tipo = respuesta.headers.get('Content-Type') ?? ''
  if (!tipo.includes('json')) return {}
  try {
    const cuerpo: unknown = await respuesta.json()
    if (!esObjeto(cuerpo)) return {}
    return {
      title: typeof cuerpo.title === 'string' ? cuerpo.title : undefined,
      detail: typeof cuerpo.detail === 'string' ? cuerpo.detail : undefined,
      errores: aErrores(cuerpo.errores),
    }
  } catch {
    return {}
  }
}

async function crearApiError(respuesta: Response): Promise<ApiError> {
  const problema = await leerProblema(respuesta)
  const title = problema.title ?? TITULOS_POR_ESTADO[respuesta.status] ?? 'Error del servidor'
  const detail = problema.detail ?? 'No fue posible completar la operación. Intente de nuevo.'
  return new ApiError(respuesta.status, title, detail, problema.errores ?? [])
}

/** Si aún no existe la cookie CSRF, la solicita al servidor (GET /api/auth/sesion la emite). */
async function asegurarTokenCsrf(): Promise<string | null> {
  const actual = leerCookie(COOKIE_CSRF)
  if (actual) return actual
  try {
    await fetch(RUTA_SESION, { credentials: 'include', headers: { Accept: 'application/json' } })
  } catch {
    return null
  }
  return leerCookie(COOKIE_CSRF)
}

/** Ejecuta la petición y lanza ApiError si la respuesta no es exitosa. */
export async function enviar(ruta: string, opciones: OpcionesPeticion = {}): Promise<Response> {
  const metodo = opciones.metodo ?? 'GET'
  const encabezados = new Headers({ Accept: 'application/json' })
  let cuerpo: BodyInit | undefined

  if (opciones.cuerpo instanceof FormData) {
    cuerpo = opciones.cuerpo
  } else if (opciones.cuerpo !== undefined) {
    encabezados.set('Content-Type', 'application/json')
    cuerpo = JSON.stringify(opciones.cuerpo)
  }

  if (metodo !== 'GET') {
    const token = await asegurarTokenCsrf()
    if (token) encabezados.set(ENCABEZADO_CSRF, token)
  }

  let respuesta: Response
  try {
    respuesta = await fetch(ruta, {
      method: metodo,
      credentials: 'include',
      headers: encabezados,
      body: cuerpo,
      signal: opciones.senal,
    })
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error
    throw new ApiError(
      0,
      'Sin conexión',
      'No fue posible comunicarse con el servidor. Verifique su conexión e intente de nuevo.',
    )
  }

  if (!respuesta.ok) {
    const error = await crearApiError(respuesta)
    if (respuesta.status === 401 && !ruta.startsWith('/api/auth/')) {
      manejadorNoAutenticado?.()
    }
    throw error
  }
  return respuesta
}

/** Ejecuta la petición y devuelve el cuerpo JSON de la respuesta. */
export async function peticionJson<T>(ruta: string, opciones: OpcionesPeticion = {}): Promise<T> {
  const respuesta = await enviar(ruta, opciones)
  return (await respuesta.json()) as T
}

/** Normaliza cualquier error en un ApiError para mostrarlo en pantalla. */
export function aApiError(error: unknown): ApiError {
  if (error instanceof ApiError) return error
  return new ApiError(0, 'Error inesperado', 'Ocurrió un error inesperado. Intente de nuevo.')
}
