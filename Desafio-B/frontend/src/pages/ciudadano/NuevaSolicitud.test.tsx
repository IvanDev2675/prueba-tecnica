import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes, useParams } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from '../../api/cliente'
import { predios, radicar, tiposModificacion } from '../../api/servicios'
import { NuevaSolicitud } from './NuevaSolicitud'

vi.mock('../../api/servicios')

const DESCRIPCION = 'Ampliación de una habitación en el segundo piso.'

function DetalleDePrueba() {
  const { radicado } = useParams()
  return <p>Detalle de {radicado}</p>
}

function renderizar() {
  return render(
    <MemoryRouter initialEntries={['/ciudadano/solicitudes/nueva']}>
      <Routes>
        <Route path="/ciudadano/solicitudes/nueva" element={<NuevaSolicitud />} />
        <Route path="/ciudadano/solicitudes/:radicado" element={<DetalleDePrueba />} />
      </Routes>
    </MemoryRouter>,
  )
}

async function diligenciarSinAnexos(user: ReturnType<typeof userEvent.setup>) {
  await user.selectOptions(await screen.findByLabelText(/^Predio/), 'MOSQ-DEMO-0001')
  await user.selectOptions(screen.getByLabelText(/Tipo de modificación/), 'AMPLIACION')
  await user.type(screen.getByLabelText(/Descripción de la obra/), DESCRIPCION)
  await user.type(screen.getByLabelText(/Área a intervenir/), '18.5')
  await user.click(screen.getByLabelText(/Autorizo el tratamiento de mis datos personales/))
}

const pdf = () => new File(['%PDF-1.4 demo ficticio'], 'planos.pdf', { type: 'application/pdf' })

describe('NuevaSolicitud', () => {
  beforeEach(() => {
    vi.mocked(predios).mockResolvedValue([
      { numeroPredial: 'MOSQ-DEMO-0001', direccion: 'Calle Ficticia 1 # 2-3, Mosquera (demo)' },
    ])
    vi.mocked(tiposModificacion).mockResolvedValue([{ codigo: 'AMPLIACION', nombre: 'Ampliación' }])
    vi.mocked(radicar).mockReset()
  })

  it('enviar sin anexos muestra "Debe adjuntar al menos un soporte." y no llama a la API', async () => {
    const user = userEvent.setup()
    renderizar()
    await diligenciarSinAnexos(user)

    await user.click(screen.getByRole('button', { name: 'Radicar solicitud' }))

    expect(await screen.findByText('Debe adjuntar al menos un soporte.')).toBeInTheDocument()
    expect(radicar).not.toHaveBeenCalled()
  })

  it('valida todos los campos obligatorios antes de enviar', async () => {
    const user = userEvent.setup()
    renderizar()
    await user.click(await screen.findByRole('button', { name: 'Radicar solicitud' }))

    expect(screen.getByText('Debe autorizar el tratamiento de datos personales.')).toBeInTheDocument()
    expect(screen.getByText('La descripción debe tener entre 20 y 1000 caracteres.')).toBeInTheDocument()
    expect(screen.getByLabelText(/^Predio/)).toHaveAttribute('aria-invalid', 'true')
    expect(radicar).not.toHaveBeenCalled()
  })

  it('rechaza en el cliente un anexo de tipo no permitido', async () => {
    const user = userEvent.setup({ applyAccept: false })
    renderizar()
    await diligenciarSinAnexos(user)
    await user.upload(screen.getByLabelText(/^Anexos/), new File(['x'], 'planos.exe'))

    await user.click(screen.getByRole('button', { name: 'Radicar solicitud' }))

    expect(screen.getByText('planos.exe: tipo no permitido. Use PDF, JPG o PNG.')).toBeInTheDocument()
    expect(radicar).not.toHaveBeenCalled()
  })

  it('reutiliza la clave de idempotencia al reintentar y navega al detalle con el radicado', async () => {
    vi.mocked(radicar)
      .mockRejectedValueOnce(new ApiError(0, 'Sin conexión', 'No fue posible comunicarse con el servidor.'))
      .mockResolvedValueOnce({
        radicado: 'MOS-2026-000001',
        estado: 'RADICADA',
        fechaRadicacion: '2026-12-08T20:04:05.123Z',
      })
    const user = userEvent.setup()
    renderizar()
    await diligenciarSinAnexos(user)
    const archivo = pdf()
    await user.upload(screen.getByLabelText(/^Anexos/), archivo)
    expect(screen.getByRole('button', { name: 'Quitar planos.pdf' })).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Radicar solicitud' }))
    expect(await screen.findByText(/Puede reintentar: el envío no se duplicará/)).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Radicar solicitud' }))

    expect(await screen.findByText('Detalle de MOS-2026-000001')).toBeInTheDocument()
    expect(radicar).toHaveBeenCalledTimes(2)
    const [datos, anexos] = vi.mocked(radicar).mock.calls[0]
    expect(datos).toEqual({
      claveIdempotencia: expect.stringMatching(/^[0-9a-f-]{36}$/),
      numeroPredial: 'MOSQ-DEMO-0001',
      tipoModificacion: 'AMPLIACION',
      descripcion: DESCRIPCION,
      areaM2: 18.5,
      autorizaTratamientoDatos: true,
    })
    expect(anexos).toEqual([archivo])
    expect(vi.mocked(radicar).mock.calls[1][0].claveIdempotencia).toBe(datos.claveIdempotencia)
  })

  it('muestra bajo cada campo los errores que devuelve el servidor', async () => {
    vi.mocked(radicar).mockRejectedValueOnce(
      new ApiError(400, 'Datos inválidos', 'La solicitud tiene datos inválidos.', [
        { campo: 'numeroPredial', mensaje: 'El predio indicado no está asociado a su cuenta.' },
        { campo: 'anexos[0]', mensaje: 'planos.pdf: el contenido no corresponde al tipo indicado.' },
      ]),
    )
    const user = userEvent.setup()
    renderizar()
    await diligenciarSinAnexos(user)
    await user.upload(screen.getByLabelText(/^Anexos/), pdf())

    await user.click(screen.getByRole('button', { name: 'Radicar solicitud' }))

    expect(await screen.findByText('El predio indicado no está asociado a su cuenta.')).toBeInTheDocument()
    expect(screen.getByText('planos.pdf: el contenido no corresponde al tipo indicado.')).toBeInTheDocument()
    expect(screen.getByText('La solicitud no fue radicada. Revise los datos marcados.')).toBeInTheDocument()
    expect(screen.getByLabelText(/Descripción de la obra/)).toHaveValue(DESCRIPCION)
  })
})
