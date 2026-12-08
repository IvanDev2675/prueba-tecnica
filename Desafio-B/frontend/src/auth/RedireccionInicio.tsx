import { Navigate } from 'react-router'
import { Cargando } from '../components/Cargando'
import { rutaInicio } from './rutas'
import { useSesion } from './useSesion'

export function RedireccionInicio() {
  const { cargando, usuario } = useSesion()
  if (cargando) return <Cargando texto="Verificando la sesión…" />
  return <Navigate to={usuario ? rutaInicio(usuario.rol) : '/ingresar'} replace />
}
