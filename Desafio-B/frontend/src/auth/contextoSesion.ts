import { createContext } from 'react'
import type { Usuario } from '../api/tipos'

export interface ValorSesion {
  /** `cargando` mientras se consulta GET /api/auth/sesion al iniciar. */
  cargando: boolean
  usuario: Usuario | null
  /** Verdadero cuando la API respondió 401 y se cerró la sesión local. */
  sesionExpirada: boolean
  ingresar: (correo: string, contrasena: string) => Promise<Usuario>
  salir: () => Promise<void>
}

export const ContextoSesion = createContext<ValorSesion | null>(null)
