import { CircleAlert, CircleCheck, Info, TriangleAlert, type LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'

export type TipoAlerta = 'error' | 'exito' | 'info' | 'aviso'

const estilos: Record<TipoAlerta, { clase: string; icono: LucideIcon }> = {
  error: { clase: 'border-red-200 bg-red-50 text-red-900', icono: CircleAlert },
  exito: { clase: 'border-green-200 bg-green-50 text-green-900', icono: CircleCheck },
  info: { clase: 'border-primario-200 bg-primario-50 text-primario-900', icono: Info },
  aviso: { clase: 'border-amber-200 bg-amber-50 text-amber-900', icono: TriangleAlert },
}

interface Props {
  tipo?: TipoAlerta
  titulo?: ReactNode
  children?: ReactNode
  acciones?: ReactNode
  className?: string
}

export function Alerta({ tipo = 'info', titulo, children, acciones, className = '' }: Props) {
  const { clase, icono: Icono } = estilos[tipo]
  return (
    <div
      role={tipo === 'error' ? 'alert' : 'status'}
      aria-live="polite"
      className={`flex gap-3 rounded-lg border p-4 text-sm ${clase} ${className}`}
    >
      <Icono aria-hidden="true" className="mt-0.5 size-5 shrink-0" />
      <div className="min-w-0 flex-1 space-y-1">
        {titulo && <p className="font-semibold">{titulo}</p>}
        {children && <div className="break-words">{children}</div>}
        {acciones && <div className="flex flex-wrap gap-2 pt-2">{acciones}</div>}
      </div>
    </div>
  )
}
