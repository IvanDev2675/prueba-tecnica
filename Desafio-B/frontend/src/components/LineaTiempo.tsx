import { ArrowRight } from 'lucide-react'
import type { Actuacion } from '../api/tipos'
import { etiquetaAccion, etiquetaActorRol, formatearFecha } from '../formato'
import { EstadoBadge } from './EstadoBadge'

const colorPunto: Record<Actuacion['accion'], string> = {
  RADICACION: 'ring-blue-500',
  INICIO_REVISION: 'ring-amber-500',
  APROBACION: 'ring-green-600',
  RECHAZO: 'ring-red-600',
  PAGO_CONFIRMADO: 'ring-green-600',
}

function CambioEstado({ actuacion }: { actuacion: Actuacion }) {
  const { estadoAnterior, estadoNuevo } = actuacion
  if (estadoAnterior && estadoNuevo && estadoAnterior !== estadoNuevo) {
    return (
      <div className="mt-2 flex flex-wrap items-center gap-1.5">
        <EstadoBadge estado={estadoAnterior} />
        <ArrowRight aria-hidden="true" className="size-4 text-slate-400" />
        <span className="sr-only">pasó a</span>
        <EstadoBadge estado={estadoNuevo} />
      </div>
    )
  }
  if (estadoNuevo) {
    return (
      <div className="mt-2 flex flex-wrap items-center gap-1.5 text-xs text-slate-600">
        <span>Estado:</span>
        <EstadoBadge estado={estadoNuevo} />
      </div>
    )
  }
  return null
}

export function LineaTiempo({ actuaciones }: { actuaciones: Actuacion[] }) {
  if (actuaciones.length === 0) {
    return <p className="text-sm text-slate-500">Sin actuaciones registradas.</p>
  }
  return (
    <ol className="relative ml-2 space-y-6 border-l-2 border-slate-200 pl-6">
      {actuaciones.map((actuacion, indice) => (
        <li key={`${actuacion.fecha}-${actuacion.accion}-${indice}`} className="relative">
          <span
            aria-hidden="true"
            className={`absolute top-1 -left-[33px] size-4 rounded-full bg-white ring-4 ${colorPunto[actuacion.accion]}`}
          />
          <div className="flex flex-wrap items-baseline justify-between gap-x-3 gap-y-1">
            <p className="font-semibold text-slate-900">{etiquetaAccion[actuacion.accion]}</p>
            <time dateTime={actuacion.fecha} className="text-xs text-slate-500">
              {formatearFecha(actuacion.fecha)}
            </time>
          </div>
          <CambioEstado actuacion={actuacion} />
          {actuacion.observacion && (
            <p className="mt-2 rounded-md border border-slate-200 bg-slate-50 p-2 text-sm whitespace-pre-wrap text-slate-700">
              <span className="font-medium">
                {actuacion.accion === 'RECHAZO' ? 'Motivo: ' : 'Observación: '}
              </span>
              {actuacion.observacion}
            </p>
          )}
          <p className="mt-1.5 text-xs text-slate-500">
            Realizada por: {etiquetaActorRol[actuacion.actorRol]}
            {actuacion.actorNombre && ` · ${actuacion.actorNombre}`}
          </p>
        </li>
      ))}
    </ol>
  )
}
