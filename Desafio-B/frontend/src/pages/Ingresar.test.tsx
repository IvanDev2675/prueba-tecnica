import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import { ApiError } from '../api/cliente'
import { ContextoSesion, type ValorSesion } from '../auth/contextoSesion'
import { Ingresar } from './Ingresar'

function renderizar(ingresar: ValorSesion['ingresar']) {
  const valor: ValorSesion = { cargando: false, usuario: null, sesionExpirada: false, ingresar, salir: vi.fn() }
  render(
    <ContextoSesion.Provider value={valor}>
      <MemoryRouter initialEntries={['/ingresar']}>
        <Ingresar />
      </MemoryRouter>
    </ContextoSesion.Provider>,
  )
}

describe('Ingresar', () => {
  it('autocompleta una cuenta de demostración y muestra un error genérico ante un 401', async () => {
    const ingresar = vi.fn<ValorSesion['ingresar']>().mockRejectedValue(
      new ApiError(401, 'Credenciales inválidas', 'Credenciales inválidas'),
    )
    const user = userEvent.setup()
    renderizar(ingresar)

    await user.click(screen.getByRole('button', { name: 'Usar esta cuenta: ana.demo@demo.mosquera.test' }))
    expect(screen.getByLabelText(/Correo electrónico/)).toHaveValue('ana.demo@demo.mosquera.test')
    expect(screen.getByLabelText(/Contraseña/)).toHaveValue('Demo2026*')

    await user.click(screen.getByRole('button', { name: 'Ingresar' }))

    expect(ingresar).toHaveBeenCalledWith('ana.demo@demo.mosquera.test', 'Demo2026*')
    expect(await screen.findByText('Correo o contraseña incorrectos.')).toBeInTheDocument()
  })

  it('no llama a la API si faltan el correo o la contraseña', async () => {
    const ingresar = vi.fn<ValorSesion['ingresar']>()
    const user = userEvent.setup()
    renderizar(ingresar)

    await user.click(screen.getByRole('button', { name: 'Ingresar' }))

    expect(screen.getByText('Escriba su correo.')).toBeInTheDocument()
    expect(screen.getByText('Escriba su contraseña.')).toBeInTheDocument()
    expect(ingresar).not.toHaveBeenCalled()
  })
})
