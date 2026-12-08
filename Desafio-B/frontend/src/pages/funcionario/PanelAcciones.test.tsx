import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from '../../api/cliente'
import { transicion } from '../../api/servicios'
import { crearDetalle } from '../../test/fixtures'
import { PanelAcciones } from './PanelAcciones'

vi.mock('../../api/servicios')

const MOTIVO = 'Faltan planos firmados por un profesional.'

function renderizar(detalle = crearDetalle({ estado: 'EN_REVISION' })) {
  const onActualizada = vi.fn()
  const onRecargar = vi.fn()
  render(<PanelAcciones detalle={detalle} onActualizada={onActualizada} onRecargar={onRecargar} />)
  return { onActualizada, onRecargar }
}

describe('PanelAcciones', () => {
  beforeEach(() => {
    vi.mocked(transicion).mockReset()
  })

  it('en EN_REVISION, "Rechazar" sin motivo muestra el error y no llama a la API', async () => {
    const user = userEvent.setup()
    renderizar()

    await user.click(screen.getByRole('button', { name: 'Rechazar' }))

    expect(screen.getByText('El motivo del rechazo debe tener entre 10 y 500 caracteres.')).toBeInTheDocument()
    expect(screen.getByLabelText(/Motivo del rechazo/)).toHaveAttribute('aria-invalid', 'true')
    expect(transicion).not.toHaveBeenCalled()
  })

  it('en EN_REVISION, un motivo demasiado corto tampoco llama a la API', async () => {
    const user = userEvent.setup()
    renderizar()

    await user.type(screen.getByLabelText(/Motivo del rechazo/), 'Corto')
    await user.click(screen.getByRole('button', { name: 'Rechazar' }))

    expect(screen.getByText('El motivo del rechazo debe tener entre 10 y 500 caracteres.')).toBeInTheDocument()
    expect(transicion).not.toHaveBeenCalled()
  })

  it('con motivo válido llama a la API con RECHAZAR y el estado esperado', async () => {
    const actualizado = crearDetalle({ estado: 'RECHAZADA', motivoRechazo: MOTIVO, version: 3 })
    vi.mocked(transicion).mockResolvedValue(actualizado)
    const user = userEvent.setup()
    const { onActualizada } = renderizar()

    await user.type(screen.getByLabelText(/Motivo del rechazo/), MOTIVO)
    await user.click(screen.getByRole('button', { name: 'Rechazar' }))

    expect(transicion).toHaveBeenCalledWith('MOS-2026-000001', {
      accion: 'RECHAZAR',
      estadoEsperado: 'EN_REVISION',
      observacion: MOTIVO,
    })
    expect(onActualizada).toHaveBeenCalledWith(actualizado, 'RECHAZAR')
  })

  it('aprobar no exige observación ni pago verificado', async () => {
    vi.mocked(transicion).mockResolvedValue(crearDetalle({ estado: 'APROBADA' }))
    const user = userEvent.setup()
    renderizar()

    expect(screen.getAllByText(/Pago pendiente/).length).toBeGreaterThan(0)
    await user.click(screen.getByRole('button', { name: 'Aprobar' }))

    expect(transicion).toHaveBeenCalledWith('MOS-2026-000001', {
      accion: 'APROBAR',
      estadoEsperado: 'EN_REVISION',
      observacion: null,
    })
  })

  it('en RADICADA solo ofrece "Iniciar revisión"', async () => {
    vi.mocked(transicion).mockResolvedValue(crearDetalle({ estado: 'EN_REVISION' }))
    const user = userEvent.setup()
    renderizar(crearDetalle({ estado: 'RADICADA' }))

    expect(screen.queryByRole('button', { name: 'Aprobar' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Rechazar' })).not.toBeInTheDocument()
    await user.type(screen.getByLabelText(/Observación/), 'Se revisarán los planos.')
    await user.click(screen.getByRole('button', { name: 'Iniciar revisión' }))

    expect(transicion).toHaveBeenCalledWith('MOS-2026-000001', {
      accion: 'INICIAR_REVISION',
      estadoEsperado: 'RADICADA',
      observacion: 'Se revisarán los planos.',
    })
  })

  it('en un estado final no ofrece acciones', () => {
    renderizar(crearDetalle({ estado: 'APROBADA' }))

    expect(screen.getByText('La solicitud está en un estado final.')).toBeInTheDocument()
    expect(screen.queryAllByRole('button')).toHaveLength(0)
  })

  it('ante un 409 muestra el aviso con el detalle del servidor y permite recargar', async () => {
    vi.mocked(transicion).mockRejectedValue(
      new ApiError(409, 'La solicitud cambió de estado', 'La solicitud ya no está En revisión.'),
    )
    const user = userEvent.setup()
    const { onRecargar, onActualizada } = renderizar()

    await user.click(screen.getByRole('button', { name: 'Aprobar' }))

    expect(
      await screen.findByText('La solicitud cambió de estado o la transición no está permitida.'),
    ).toBeInTheDocument()
    expect(screen.getByText('La solicitud ya no está En revisión.')).toBeInTheDocument()
    expect(onActualizada).not.toHaveBeenCalled()
    await user.click(screen.getByRole('button', { name: 'Recargar' }))
    expect(onRecargar).toHaveBeenCalledTimes(1)
  })
})
