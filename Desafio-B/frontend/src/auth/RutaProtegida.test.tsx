import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import type { Usuario } from '../api/tipos'
import { ContextoSesion, type ValorSesion } from './contextoSesion'
import { RutaProtegida } from './RutaProtegida'

function renderizar(usuario: Usuario | null, ruta = '/ciudadano/solicitudes') {
  const valor: ValorSesion = {
    cargando: false,
    usuario,
    sesionExpirada: false,
    ingresar: vi.fn(),
    salir: vi.fn(),
  }
  render(
    <ContextoSesion.Provider value={valor}>
      <MemoryRouter initialEntries={[ruta]}>
        <Routes>
          <Route path="/ingresar" element={<p>Pantalla de ingreso</p>} />
          <Route element={<RutaProtegida rol="CIUDADANO" />}>
            <Route path="/ciudadano/solicitudes" element={<p>Mis solicitudes</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </ContextoSesion.Provider>,
  )
}

describe('RutaProtegida', () => {
  it('sin sesión redirige a /ingresar', () => {
    renderizar(null)
    expect(screen.getByText('Pantalla de ingreso')).toBeInTheDocument()
  })

  it('con el rol equivocado muestra "No tiene permiso para ver esta página"', () => {
    renderizar({ nombre: 'Laura Demo', correo: 'laura.funcionaria@demo.mosquera.test', rol: 'FUNCIONARIO' })
    expect(screen.getByRole('heading', { name: 'No tiene permiso para ver esta página' })).toBeInTheDocument()
    expect(screen.queryByText('Mis solicitudes')).not.toBeInTheDocument()
  })

  it('con el rol correcto muestra la página', () => {
    renderizar({ nombre: 'Ana Demo', correo: 'ana.demo@demo.mosquera.test', rol: 'CIUDADANO' })
    expect(screen.getByText('Mis solicitudes')).toBeInTheDocument()
  })
})
