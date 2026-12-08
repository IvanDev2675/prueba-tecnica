import { CircleAlert } from 'lucide-react'
import type { ReactNode } from 'react'

export interface PropsControl {
  id: string
  'aria-describedby'?: string
  'aria-invalid'?: true
}

interface Props {
  id: string
  etiqueta: ReactNode
  error?: string
  ayuda?: ReactNode
  requerido?: boolean
  className?: string
  /** Recibe el id y los atributos ARIA que asocian la ayuda y el error al control. */
  children: (control: PropsControl) => ReactNode
}

export function Campo({ id, etiqueta, error, ayuda, requerido, className = '', children }: Props) {
  const idAyuda = `${id}-ayuda`
  const idError = `${id}-error`
  const describedBy = [ayuda ? idAyuda : null, error ? idError : null].filter(Boolean).join(' ')

  return (
    <div className={className}>
      <label htmlFor={id} className="block text-sm font-medium text-slate-800">
        {etiqueta}
        {requerido && (
          <span aria-hidden="true" className="ml-0.5 text-red-600">
            *
          </span>
        )}
      </label>
      <div className="mt-1.5">
        {children({
          id,
          'aria-describedby': describedBy || undefined,
          'aria-invalid': error ? true : undefined,
        })}
      </div>
      {ayuda && (
        <div id={idAyuda} className="mt-1 text-xs text-slate-500">
          {ayuda}
        </div>
      )}
      {error && <MensajeError id={idError}>{error}</MensajeError>}
    </div>
  )
}

export function MensajeError({ id, children }: { id?: string; children: ReactNode }) {
  return (
    <p id={id} className="mt-1 flex items-start gap-1 text-sm text-red-700">
      <CircleAlert aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
      <span>{children}</span>
    </p>
  )
}
