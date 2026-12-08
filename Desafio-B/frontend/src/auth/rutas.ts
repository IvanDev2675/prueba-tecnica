import type { Rol } from '../api/tipos'

export function rutaInicio(rol: Rol): string {
  return rol === 'FUNCIONARIO' ? '/funcionario/bandeja' : '/ciudadano/solicitudes'
}

/** Indica si, tras ingresar, se puede volver a la ruta solicitada con el rol del usuario. */
export function rutaPermitida(ruta: string, rol: Rol): boolean {
  if (rol === 'FUNCIONARIO') return ruta.startsWith('/funcionario/')
  return ruta.startsWith('/ciudadano/') || ruta.startsWith('/pasarela-simulada')
}
