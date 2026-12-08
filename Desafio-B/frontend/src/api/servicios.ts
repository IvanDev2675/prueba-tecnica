import { enviar, peticionJson } from './cliente'
import type {
  DatosRadicacion,
  DetalleSolicitud,
  EstadoSolicitud,
  PeticionTransaccionSimulada,
  PeticionTransicion,
  Predio,
  RespuestaRadicacion,
  RespuestaSesion,
  RespuestaSimulador,
  ResumenSolicitud,
  TipoModificacion,
} from './tipos'

const segmento = (valor: string): string => encodeURIComponent(valor)

// Autenticación

export function sesion(): Promise<RespuestaSesion> {
  return peticionJson<RespuestaSesion>('/api/auth/sesion')
}

export function login(correo: string, contrasena: string): Promise<RespuestaSesion> {
  return peticionJson<RespuestaSesion>('/api/auth/login', {
    metodo: 'POST',
    cuerpo: { correo, contrasena },
  })
}

export async function logout(): Promise<void> {
  await enviar('/api/auth/logout', { metodo: 'POST' })
}

// Catálogos y predios

export function tiposModificacion(): Promise<TipoModificacion[]> {
  return peticionJson<TipoModificacion[]>('/api/tipos-modificacion')
}

export function predios(): Promise<Predio[]> {
  return peticionJson<Predio[]>('/api/predios')
}

// Ciudadano

export function radicar(datos: DatosRadicacion, anexos: readonly File[]): Promise<RespuestaRadicacion> {
  const formulario = new FormData()
  formulario.append('datos', new Blob([JSON.stringify(datos)], { type: 'application/json' }))
  for (const anexo of anexos) {
    formulario.append('anexos', anexo, anexo.name)
  }
  return peticionJson<RespuestaRadicacion>('/api/solicitudes', { metodo: 'POST', cuerpo: formulario })
}

export function misSolicitudes(radicado?: string): Promise<ResumenSolicitud[]> {
  const parametros = new URLSearchParams()
  if (radicado) parametros.set('radicado', radicado)
  const consulta = parametros.toString()
  return peticionJson<ResumenSolicitud[]>(`/api/solicitudes${consulta ? `?${consulta}` : ''}`)
}

export function detalleSolicitud(radicado: string): Promise<DetalleSolicitud> {
  return peticionJson<DetalleSolicitud>(`/api/solicitudes/${segmento(radicado)}`)
}

export function urlAnexoCiudadano(radicado: string, anexoId: string): string {
  return `/api/solicitudes/${segmento(radicado)}/anexos/${segmento(anexoId)}`
}

// Funcionario

export function bandeja(estado?: EstadoSolicitud): Promise<ResumenSolicitud[]> {
  const parametros = new URLSearchParams()
  if (estado) parametros.set('estado', estado)
  const consulta = parametros.toString()
  return peticionJson<ResumenSolicitud[]>(`/api/bandeja${consulta ? `?${consulta}` : ''}`)
}

export function detalleBandeja(radicado: string): Promise<DetalleSolicitud> {
  return peticionJson<DetalleSolicitud>(`/api/bandeja/${segmento(radicado)}`)
}

export function urlAnexoBandeja(radicado: string, anexoId: string): string {
  return `/api/bandeja/${segmento(radicado)}/anexos/${segmento(anexoId)}`
}

export function transicion(radicado: string, peticion: PeticionTransicion): Promise<DetalleSolicitud> {
  return peticionJson<DetalleSolicitud>(`/api/bandeja/${segmento(radicado)}/transiciones`, {
    metodo: 'POST',
    cuerpo: peticion,
  })
}

// Pasarela simulada

export function simularPago(peticion: PeticionTransaccionSimulada): Promise<RespuestaSimulador> {
  return peticionJson<RespuestaSimulador>('/api/simulador-pasarela/transacciones', {
    metodo: 'POST',
    cuerpo: peticion,
  })
}

export function reenviarConfirmacion(transaccionId: string): Promise<RespuestaSimulador> {
  return peticionJson<RespuestaSimulador>(
    `/api/simulador-pasarela/transacciones/${segmento(transaccionId)}/reenvios`,
    { metodo: 'POST' },
  )
}
