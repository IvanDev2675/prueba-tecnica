import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import type { EstadoSolicitud } from '../api/tipos'
import { EstadoBadge } from './EstadoBadge'
import { PagoBadge } from './PagoBadge'

describe('EstadoBadge', () => {
  it.each<[EstadoSolicitud, string]>([
    ['RADICADA', 'Radicada'],
    ['EN_REVISION', 'En revisión'],
    ['APROBADA', 'Aprobada'],
    ['RECHAZADA', 'Rechazada'],
  ])('muestra %s como "%s"', (estado, etiqueta) => {
    render(<EstadoBadge estado={estado} />)
    expect(screen.getByText(etiqueta)).toBeInTheDocument()
    expect(screen.queryByText(estado)).not.toBeInTheDocument()
  })
})

describe('PagoBadge', () => {
  it('muestra el pago pendiente y el verificado en español', () => {
    const { rerender } = render(<PagoBadge estado="PENDIENTE" />)
    expect(screen.getByText('Pago pendiente')).toBeInTheDocument()
    rerender(<PagoBadge estado="PAGADA" />)
    expect(screen.getByText('Pago verificado')).toBeInTheDocument()
  })
})
