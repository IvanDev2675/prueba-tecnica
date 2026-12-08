import { BadgeCheck, Clock } from 'lucide-react'
import type { ReactNode } from 'react'
import type { Liquidacion } from '../api/tipos'
import { formatearDinero, formatearFecha } from '../formato'
import { PagoBadge } from './PagoBadge'

interface Props {
  liquidacion: Liquidacion
  children?: ReactNode
}

export function TarjetaPago({ liquidacion, children }: Props) {
  const pagada = liquidacion.estado === 'PAGADA'
  return (
    <section aria-labelledby="titulo-pago" className="tarjeta p-5">
      <div className="flex items-start justify-between gap-3">
        <h2 id="titulo-pago" className="text-base font-semibold text-slate-900">
          Liquidación y pago
        </h2>
        <PagoBadge estado={liquidacion.estado} />
      </div>
      <dl className="mt-4 space-y-3 text-sm">
        <div className="flex justify-between gap-3">
          <dt className="text-slate-500">Referencia de pago</dt>
          <dd className="font-mono font-medium text-slate-900">{liquidacion.referencia}</dd>
        </div>
        <div className="flex justify-between gap-3">
          <dt className="text-slate-500">Valor</dt>
          <dd className="text-lg font-bold text-slate-900">{formatearDinero(liquidacion.valor)}</dd>
        </div>
      </dl>
      {pagada ? (
        <div className="mt-4 rounded-lg border border-green-200 bg-green-50 p-3 text-sm text-green-900">
          <p className="flex items-center gap-1.5 font-semibold">
            <BadgeCheck aria-hidden="true" className="size-4" />
            Pago verificado
          </p>
          <dl className="mt-2 space-y-1">
            <div className="flex flex-wrap justify-between gap-x-3">
              <dt>Fecha de pago</dt>
              <dd className="font-medium">{formatearFecha(liquidacion.fechaPago)}</dd>
            </div>
            <div className="flex flex-wrap justify-between gap-x-3">
              <dt>Id. de transacción</dt>
              <dd className="font-mono font-medium break-all">{liquidacion.transaccionId ?? '—'}</dd>
            </div>
          </dl>
        </div>
      ) : (
        <p className="mt-4 flex items-start gap-1.5 rounded-lg bg-slate-50 p-3 text-sm text-slate-600">
          <Clock aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
          Pago pendiente: aún no se ha recibido una confirmación de la pasarela.
        </p>
      )}
      {children && <div className="mt-4">{children}</div>}
    </section>
  )
}
