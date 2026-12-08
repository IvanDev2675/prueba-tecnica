import { BadgeCheck, Clock } from 'lucide-react'
import type { EstadoLiquidacion } from '../api/tipos'
import { etiquetaEstadoPago } from '../formato'

interface Props {
  estado: EstadoLiquidacion
  grande?: boolean
}

export function PagoBadge({ estado, grande = false }: Props) {
  const pagado = estado === 'PAGADA'
  const Icono = pagado ? BadgeCheck : Clock
  const clase = pagado
    ? 'bg-green-50 text-green-800 ring-green-200'
    : 'bg-slate-100 text-slate-700 ring-slate-300'
  const tamano = grande ? 'px-3 py-1 text-sm' : 'px-2.5 py-0.5 text-xs'
  return (
    <span
      className={`inline-flex items-center gap-1 whitespace-nowrap rounded-full font-semibold ring-1 ring-inset ${clase} ${tamano}`}
    >
      <Icono aria-hidden="true" className={grande ? 'size-4' : 'size-3.5'} />
      {etiquetaEstadoPago[estado]}
    </span>
  )
}
