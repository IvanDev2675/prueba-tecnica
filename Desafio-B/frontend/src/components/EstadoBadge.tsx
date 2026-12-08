import { CircleCheck, CircleX, FileText, Hourglass, type LucideIcon } from 'lucide-react'
import type { EstadoSolicitud } from '../api/tipos'
import { etiquetaEstado } from '../formato'

const estilos: Record<EstadoSolicitud, { clase: string; icono: LucideIcon }> = {
  RADICADA: { clase: 'bg-blue-50 text-blue-800 ring-blue-200', icono: FileText },
  EN_REVISION: { clase: 'bg-amber-50 text-amber-800 ring-amber-300', icono: Hourglass },
  APROBADA: { clase: 'bg-green-50 text-green-800 ring-green-200', icono: CircleCheck },
  RECHAZADA: { clase: 'bg-red-50 text-red-800 ring-red-200', icono: CircleX },
}

interface Props {
  estado: EstadoSolicitud
  grande?: boolean
}

export function EstadoBadge({ estado, grande = false }: Props) {
  const { clase, icono: Icono } = estilos[estado]
  const tamano = grande ? 'px-3 py-1 text-sm' : 'px-2.5 py-0.5 text-xs'
  return (
    <span
      className={`inline-flex items-center gap-1 whitespace-nowrap rounded-full font-semibold ring-1 ring-inset ${clase} ${tamano}`}
    >
      <Icono aria-hidden="true" className={grande ? 'size-4' : 'size-3.5'} />
      {etiquetaEstado[estado]}
    </span>
  )
}
