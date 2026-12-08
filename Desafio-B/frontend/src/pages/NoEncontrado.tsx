import { SearchX } from 'lucide-react'
import { Link } from 'react-router'

export function NoEncontrado() {
  return (
    <div className="mx-auto max-w-lg py-8">
      <div className="tarjeta p-8 text-center">
        <SearchX aria-hidden="true" className="mx-auto size-12 text-slate-400" />
        <h1 className="mt-4 text-xl font-bold text-slate-900">Página no encontrada</h1>
        <p className="mt-2 text-sm text-slate-600">La dirección que abrió no existe en el portal.</p>
        <Link to="/" className="boton boton-primario mt-6">
          Ir al inicio
        </Link>
      </div>
    </div>
  )
}
