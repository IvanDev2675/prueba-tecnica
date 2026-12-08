import { ArrowLeft } from 'lucide-react'
import { Link } from 'react-router'
import type { DetalleSolicitud } from '../api/tipos'
import { EstadoBadge } from './EstadoBadge'
import { PasosEstado } from './PasosEstado'

interface Props {
  detalle: DetalleSolicitud
  volverA: string
  textoVolver: string
}

export function EncabezadoSolicitud({ detalle, volverA, textoVolver }: Props) {
  return (
    <div className="space-y-4">
      <Link to={volverA} className="enlace inline-flex items-center gap-1 text-sm">
        <ArrowLeft aria-hidden="true" className="size-4" />
        {textoVolver}
      </Link>
      <div className="tarjeta p-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="text-xs font-semibold tracking-wide text-slate-500 uppercase">Radicado</p>
            <h1 className="font-mono text-2xl font-bold text-slate-900 sm:text-3xl">{detalle.radicado}</h1>
          </div>
          <EstadoBadge estado={detalle.estado} grande />
        </div>
        <div className="mt-6">
          <PasosEstado estado={detalle.estado} />
        </div>
      </div>
    </div>
  )
}
