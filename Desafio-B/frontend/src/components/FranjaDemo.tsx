import { TriangleAlert } from 'lucide-react'

export function FranjaDemo() {
  return (
    <div className="border-b border-amber-300 bg-amber-100 px-4 py-1.5 text-center text-xs font-semibold text-amber-900 sm:text-sm">
      <TriangleAlert aria-hidden="true" className="mr-1.5 inline size-4 align-[-3px]" />
      Ambiente de demostración · Todos los datos son ficticios
    </div>
  )
}
