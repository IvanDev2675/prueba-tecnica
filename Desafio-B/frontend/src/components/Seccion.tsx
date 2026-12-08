import type { ReactNode } from 'react'

interface Props {
  titulo: string
  id: string
  children: ReactNode
  acciones?: ReactNode
}

export function Seccion({ titulo, id, children, acciones }: Props) {
  return (
    <section aria-labelledby={id} className="tarjeta p-5">
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
        <h2 id={id} className="text-base font-semibold text-slate-900">
          {titulo}
        </h2>
        {acciones}
      </div>
      {children}
    </section>
  )
}
