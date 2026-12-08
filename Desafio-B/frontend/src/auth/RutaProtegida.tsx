import { Navigate, Outlet, useLocation } from 'react-router'
import type { Rol } from '../api/tipos'
import { Cargando } from '../components/Cargando'
import { NoAutorizado } from '../pages/NoAutorizado'
import { useSesion } from './useSesion'

/** Exige sesión y el rol indicado; el servidor vuelve a validar cada petición. */
export function RutaProtegida({ rol }: { rol: Rol }) {
  const { cargando, usuario } = useSesion()
  const location = useLocation()

  if (cargando) return <Cargando texto="Verificando la sesión…" />
  if (!usuario) {
    return (
      <Navigate to="/ingresar" replace state={{ desde: `${location.pathname}${location.search}` }} />
    )
  }
  if (usuario.rol !== rol) return <NoAutorizado />
  return <Outlet />
}
