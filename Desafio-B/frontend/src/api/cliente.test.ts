import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError, peticionJson, registrarManejadorNoAutenticado } from './cliente'

const TOKEN = 'token-csrf-de-prueba'

function respuestaJson(cuerpo: unknown, status = 200, tipo = 'application/json'): Response {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': tipo } })
}

function borrarCookieCsrf() {
  document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/'
}

const fetchMock = vi.fn<typeof fetch>()

function llamada(indice: number) {
  const [url, init] = fetchMock.mock.calls[indice]
  return { url, init, encabezados: new Headers(init?.headers) }
}

describe('cliente HTTP', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', fetchMock)
    document.cookie = `XSRF-TOKEN=${TOKEN}; path=/`
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    fetchMock.mockReset()
    borrarCookieCsrf()
    registrarManejadorNoAutenticado(null)
  })

  it('un POST envía X-XSRF-TOKEN con el valor de la cookie y la sesión', async () => {
    fetchMock.mockImplementation(() => Promise.resolve(respuestaJson({ radicado: 'MOS-2026-000001' })))

    await peticionJson('/api/bandeja/MOS-2026-000001/transiciones', {
      metodo: 'POST',
      cuerpo: { accion: 'INICIAR_REVISION', estadoEsperado: 'RADICADA', observacion: null },
    })

    expect(fetchMock).toHaveBeenCalledTimes(1)
    const { url, init, encabezados } = llamada(0)
    expect(url).toBe('/api/bandeja/MOS-2026-000001/transiciones')
    expect(init?.method).toBe('POST')
    expect(init?.credentials).toBe('include')
    expect(encabezados.get('X-XSRF-TOKEN')).toBe(TOKEN)
    expect(encabezados.get('Content-Type')).toBe('application/json')
  })

  it('un GET no envía X-XSRF-TOKEN', async () => {
    fetchMock.mockImplementation(() => Promise.resolve(respuestaJson([])))

    await peticionJson('/api/solicitudes')

    const { init, encabezados } = llamada(0)
    expect(init?.method).toBe('GET')
    expect(init?.credentials).toBe('include')
    expect(encabezados.has('X-XSRF-TOKEN')).toBe(false)
  })

  it('un POST multipart no fija Content-Type y sí envía el token', async () => {
    fetchMock.mockImplementation(() => Promise.resolve(respuestaJson({}, 201)))

    await peticionJson('/api/solicitudes', { metodo: 'POST', cuerpo: new FormData() })

    const { init, encabezados } = llamada(0)
    expect(init?.body).toBeInstanceOf(FormData)
    expect(encabezados.has('Content-Type')).toBe(false)
    expect(encabezados.get('X-XSRF-TOKEN')).toBe(TOKEN)
  })

  it('sin cookie CSRF la obtiene con GET /api/auth/sesion antes del POST', async () => {
    borrarCookieCsrf()
    fetchMock.mockImplementation((url) => {
      if (url === '/api/auth/sesion') {
        document.cookie = 'XSRF-TOKEN=token-nuevo; path=/'
        return Promise.resolve(respuestaJson({ autenticado: false, usuario: null }))
      }
      return Promise.resolve(respuestaJson({}))
    })

    await peticionJson('/api/auth/login', { metodo: 'POST', cuerpo: { correo: 'a', contrasena: 'b' } })

    expect(fetchMock).toHaveBeenCalledTimes(2)
    expect(llamada(0).url).toBe('/api/auth/sesion')
    expect(llamada(1).encabezados.get('X-XSRF-TOKEN')).toBe('token-nuevo')
  })

  it('convierte un error problem+json en ApiError con los errores por campo', async () => {
    const problema = {
      type: 'about:blank',
      title: 'Datos inválidos',
      status: 400,
      detail: 'La solicitud tiene datos inválidos.',
      errores: [{ campo: 'anexos[1]', mensaje: 'planos.exe: tipo no permitido. Use PDF, JPG o PNG.' }],
    }
    fetchMock.mockImplementation(() =>
      Promise.resolve(respuestaJson(problema, 400, 'application/problem+json')),
    )

    const error = await peticionJson('/api/solicitudes', { metodo: 'POST', cuerpo: {} }).catch(
      (e: unknown) => e,
    )

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({
      status: 400,
      title: 'Datos inválidos',
      detail: 'La solicitud tiene datos inválidos.',
      errores: [{ campo: 'anexos[1]', mensaje: 'planos.exe: tipo no permitido. Use PDF, JPG o PNG.' }],
    })
  })

  it('un 401 fuera de /api/auth/* notifica al manejador global', async () => {
    const manejador = vi.fn()
    registrarManejadorNoAutenticado(manejador)
    fetchMock.mockImplementation(() =>
      Promise.resolve(respuestaJson({ title: 'No autenticado', status: 401 }, 401, 'application/problem+json')),
    )

    await expect(peticionJson('/api/solicitudes')).rejects.toMatchObject({ status: 401 })
    expect(manejador).toHaveBeenCalledTimes(1)
  })

  it('un 401 del login no notifica al manejador global', async () => {
    const manejador = vi.fn()
    registrarManejadorNoAutenticado(manejador)
    fetchMock.mockImplementation(() =>
      Promise.resolve(
        respuestaJson({ title: 'Credenciales inválidas', status: 401 }, 401, 'application/problem+json'),
      ),
    )

    await expect(
      peticionJson('/api/auth/login', { metodo: 'POST', cuerpo: { correo: 'x', contrasena: 'y' } }),
    ).rejects.toMatchObject({ status: 401, title: 'Credenciales inválidas' })
    expect(manejador).not.toHaveBeenCalled()
  })

  it('un fallo de red se convierte en ApiError con estado 0', async () => {
    fetchMock.mockImplementation(() => Promise.reject(new TypeError('Failed to fetch')))

    await expect(peticionJson('/api/predios')).rejects.toMatchObject({ status: 0, title: 'Sin conexión' })
  })
})
