import { Check, X } from 'lucide-react'
import type { EstadoSolicitud } from '../api/tipos'

const indicePorEstado: Record<EstadoSolicitud, number> = {
  RADICADA: 0,
  EN_REVISION: 1,
  APROBADA: 2,
  RECHAZADA: 2,
}

export function PasosEstado({ estado }: { estado: EstadoSolicitud }) {
  const actual = indicePorEstado[estado]
  const rechazada = estado === 'RECHAZADA'
  const final = estado === 'APROBADA' || rechazada
  const pasos = [
    'Radicada',
    'En revisión',
    estado === 'APROBADA' ? 'Aprobada' : rechazada ? 'Rechazada' : 'Aprobada o rechazada',
  ]

  return (
    <ol aria-label="Progreso de la solicitud" className="flex items-start">
      {pasos.map((etiqueta, indice) => {
        const completado = indice < actual || (final && indice === actual)
        const esActual = indice === actual
        const esDecisionRechazo = rechazada && indice === 2
        const circulo = esDecisionRechazo
          ? 'bg-red-600 text-white ring-red-600'
          : completado
            ? 'bg-green-600 text-white ring-green-600'
            : esActual
              ? 'bg-white text-primario-700 ring-primario-600 ring-2'
              : 'bg-white text-slate-400 ring-slate-300'
        const estadoTexto = completado ? 'completado' : esActual ? 'paso actual' : 'pendiente'
        return (
          <li
            key={etiqueta}
            aria-current={esActual ? 'step' : undefined}
            className="relative flex flex-1 flex-col items-center text-center"
          >
            {indice > 0 && (
              <span
                aria-hidden="true"
                className={`absolute top-4 right-1/2 h-0.5 w-full -translate-y-1/2 ${indice <= actual ? 'bg-green-600' : 'bg-slate-200'}`}
              />
            )}
            <span
              aria-hidden="true"
              className={`relative z-10 flex size-8 items-center justify-center rounded-full text-sm font-bold ring-1 ${circulo}`}
            >
              {esDecisionRechazo ? (
                <X className="size-4" />
              ) : completado ? (
                <Check className="size-4" />
              ) : (
                indice + 1
              )}
            </span>
            <span
              className={`mt-2 px-1 text-xs font-medium sm:text-sm ${esActual ? 'text-slate-900' : 'text-slate-500'}`}
            >
              {etiqueta}
              <span className="sr-only"> ({estadoTexto})</span>
            </span>
          </li>
        )
      })}
    </ol>
  )
}
