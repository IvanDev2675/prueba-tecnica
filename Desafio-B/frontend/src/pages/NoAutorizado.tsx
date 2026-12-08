import { ShieldAlert } from 'lucide-react'
import { Link } from 'react-router'

export function NoAutorizado() {
  return (
    <div className="mx-auto max-w-lg py-8">
      <div className="tarjeta p-8 text-center">
        <ShieldAlert aria-hidden="true" className="mx-auto size-12 text-red-600" />
        <h1 className="mt-4 text-xl font-bold text-slate-900">No tiene permiso para ver esta página</h1>
        <p className="mt-2 text-sm text-slate-600">
          Su cuenta no tiene el rol necesario para acceder a esta sección del portal.
        </p>
        <Link to="/" className="boton boton-primario mt-6">
          Ir al inicio
        </Link>
      </div>
    </div>
  )
}
