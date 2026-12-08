import { LoaderCircle } from 'lucide-react'

export function Cargando({ texto = 'Cargando…' }: { texto?: string }) {
  return (
    <div role="status" aria-live="polite" className="flex items-center justify-center gap-2 py-12 text-slate-600">
      <LoaderCircle aria-hidden="true" className="size-5 animate-spin" />
      <span>{texto}</span>
    </div>
  )
}
