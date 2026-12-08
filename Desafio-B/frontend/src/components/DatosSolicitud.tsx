import type { ReactNode } from 'react'
import type { DetalleSolicitud } from '../api/tipos'
import { formatearArea, formatearFecha } from '../formato'

function Dato({ termino, children, ancho = false }: { termino: string; children: ReactNode; ancho?: boolean }) {
  return (
    <div className={ancho ? 'sm:col-span-2' : undefined}>
      <dt className="text-xs font-semibold tracking-wide text-slate-500 uppercase">{termino}</dt>
      <dd className="mt-1 text-sm text-slate-900">{children}</dd>
    </div>
  )
}

export function DatosSolicitud({ detalle }: { detalle: DetalleSolicitud }) {
  return (
    <dl className="grid gap-x-6 gap-y-4 sm:grid-cols-2">
      {detalle.solicitante && (
        <Dato termino="Solicitante" ancho>
          <span className="font-medium">{detalle.solicitante.nombre}</span>
          <span className="block text-slate-600">{detalle.solicitante.correo}</span>
        </Dato>
      )}
      <Dato termino="Predio">
        <span className="font-medium">{detalle.predio.numeroPredial}</span>
        <span className="block text-slate-600">{detalle.predio.direccion}</span>
      </Dato>
      <Dato termino="Tipo de modificación">{detalle.tipoModificacion.nombre}</Dato>
      <Dato termino="Área a intervenir">{formatearArea(detalle.areaM2)}</Dato>
      <Dato termino="Fecha de radicación">
        <time dateTime={detalle.fechaRadicacion}>{formatearFecha(detalle.fechaRadicacion)}</time>
      </Dato>
      {detalle.fechaRevision && (
        <Dato termino="Fecha de revisión">
          <time dateTime={detalle.fechaRevision}>{formatearFecha(detalle.fechaRevision)}</time>
        </Dato>
      )}
      <Dato termino="Descripción de la obra" ancho>
        <span className="block whitespace-pre-wrap break-words">{detalle.descripcion}</span>
      </Dato>
    </dl>
  )
}
