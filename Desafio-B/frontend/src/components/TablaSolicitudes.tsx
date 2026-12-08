import { ChevronRight } from 'lucide-react'
import { Link, useNavigate } from 'react-router'
import type { ResumenSolicitud } from '../api/tipos'
import { formatearFecha } from '../formato'
import { EstadoBadge } from './EstadoBadge'
import { PagoBadge } from './PagoBadge'

interface Props {
  solicitudes: ResumenSolicitud[]
  rutaDetalle: (radicado: string) => string
  descripcion: string
  conSolicitante?: boolean
}

export function TablaSolicitudes({ solicitudes, rutaDetalle, descripcion, conSolicitante = false }: Props) {
  const navigate = useNavigate()

  return (
    <>
      {/* Escritorio: tabla */}
      <div className="tarjeta hidden overflow-x-auto md:block">
        <table className="w-full text-left text-sm">
          <caption className="sr-only">{descripcion}</caption>
          <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold tracking-wide text-slate-500 uppercase">
            <tr>
              <th scope="col" className="px-4 py-3">Radicado</th>
              {conSolicitante && <th scope="col" className="px-4 py-3">Solicitante</th>}
              <th scope="col" className="px-4 py-3">Predio</th>
              <th scope="col" className="px-4 py-3">Tipo</th>
              <th scope="col" className="px-4 py-3">Estado</th>
              <th scope="col" className="px-4 py-3">Pago</th>
              <th scope="col" className="px-4 py-3">Radicación</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {solicitudes.map((s) => (
              <tr
                key={s.radicado}
                onClick={() => navigate(rutaDetalle(s.radicado))}
                className="cursor-pointer align-top hover:bg-primario-50/50"
              >
                <td className="px-4 py-3 whitespace-nowrap">
                  <Link to={rutaDetalle(s.radicado)} className="enlace font-mono" onClick={(e) => e.stopPropagation()}>
                    {s.radicado}
                  </Link>
                </td>
                {conSolicitante && (
                  <td className="px-4 py-3">
                    <span className="block font-medium text-slate-900">{s.solicitante?.nombre ?? '—'}</span>
                    <span className="block text-xs text-slate-500">{s.solicitante?.correo}</span>
                  </td>
                )}
                <td className="px-4 py-3">
                  <span className="block font-medium text-slate-900">{s.numeroPredial}</span>
                  <span className="block text-xs text-slate-500">{s.direccionPredio}</span>
                </td>
                <td className="px-4 py-3">{s.tipoModificacion}</td>
                <td className="px-4 py-3">
                  <EstadoBadge estado={s.estado} />
                </td>
                <td className="px-4 py-3">
                  <PagoBadge estado={s.estadoPago} />
                </td>
                <td className="px-4 py-3 whitespace-nowrap text-slate-600">
                  <time dateTime={s.fechaRadicacion}>{formatearFecha(s.fechaRadicacion)}</time>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Móvil: tarjetas */}
      <ul aria-label={descripcion} className="space-y-3 md:hidden">
        {solicitudes.map((s) => (
          <li key={s.radicado}>
            <Link to={rutaDetalle(s.radicado)} className="tarjeta block p-4 hover:border-primario-300">
              <div className="flex items-start justify-between gap-2">
                <span className="font-mono font-semibold text-primario-700">{s.radicado}</span>
                <ChevronRight aria-hidden="true" className="size-5 shrink-0 text-slate-400" />
              </div>
              <div className="mt-2 flex flex-wrap gap-1.5">
                <EstadoBadge estado={s.estado} />
                <PagoBadge estado={s.estadoPago} />
              </div>
              <dl className="mt-3 space-y-1 text-sm">
                {s.solicitante && (
                  <div>
                    <dt className="sr-only">Solicitante</dt>
                    <dd className="font-medium text-slate-900">{s.solicitante.nombre}</dd>
                  </div>
                )}
                <div>
                  <dt className="sr-only">Predio</dt>
                  <dd className="text-slate-700">
                    {s.numeroPredial} · {s.direccionPredio}
                  </dd>
                </div>
                <div>
                  <dt className="sr-only">Tipo de modificación</dt>
                  <dd className="text-slate-700">{s.tipoModificacion}</dd>
                </div>
                <div>
                  <dt className="sr-only">Fecha de radicación</dt>
                  <dd className="text-xs text-slate-500">
                    Radicada el <time dateTime={s.fechaRadicacion}>{formatearFecha(s.fechaRadicacion)}</time>
                  </dd>
                </div>
              </dl>
            </Link>
          </li>
        ))}
      </ul>
    </>
  )
}
