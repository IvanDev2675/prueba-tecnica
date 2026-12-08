import { Download, FileImage, FileText } from 'lucide-react'
import type { Anexo } from '../api/tipos'
import { formatearTamano } from '../formato'

interface Props {
  anexos: Anexo[]
  urlAnexo: (anexoId: string) => string
}

export function ListaAnexos({ anexos, urlAnexo }: Props) {
  if (anexos.length === 0) {
    return <p className="text-sm text-slate-500">La solicitud no tiene anexos.</p>
  }
  return (
    <ul className="divide-y divide-slate-200 rounded-lg border border-slate-200">
      {anexos.map((anexo) => {
        const Icono = anexo.tipoContenido.startsWith('image/') ? FileImage : FileText
        return (
          <li key={anexo.id} className="flex flex-wrap items-center gap-3 p-3">
            <Icono aria-hidden="true" className="size-5 shrink-0 text-slate-500" />
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-medium text-slate-900" title={anexo.nombre}>
                {anexo.nombre}
              </p>
              <p className="text-xs text-slate-500">{formatearTamano(anexo.tamanoBytes)}</p>
            </div>
            <a
              href={urlAnexo(anexo.id)}
              aria-label={`Descargar ${anexo.nombre}`}
              className="boton boton-secundario py-1.5"
            >
              <Download aria-hidden="true" className="size-4" />
              Descargar
            </a>
          </li>
        )
      })}
    </ul>
  )
}
