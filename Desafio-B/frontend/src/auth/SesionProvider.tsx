import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router'
import { ApiError, registrarManejadorNoAutenticado } from '../api/cliente'
import { login, logout, sesion } from '../api/servicios'
import type { Usuario } from '../api/tipos'
import { ContextoSesion, type ValorSesion } from './contextoSesion'

export function SesionProvider({ children }: { children: ReactNode }) {
  const navigate = useNavigate()
  const [cargando, setCargando] = useState(true)
  const [usuario, setUsuario] = useState<Usuario | null>(null)
  const [sesionExpirada, setSesionExpirada] = useState(false)

  // Consultar la sesión al iniciar también hace que el servidor emita la cookie CSRF.
  useEffect(() => {
    let activo = true
    sesion()
      .then(
        (respuesta) => {
          if (activo) setUsuario(respuesta.autenticado ? respuesta.usuario : null)
        },
        () => {
          if (activo) setUsuario(null)
        },
      )
      .finally(() => {
        if (activo) setCargando(false)
      })
    return () => {
      activo = false
    }
  }, [])

  useEffect(() => {
    registrarManejadorNoAutenticado(() => {
      const desde = `${window.location.pathname}${window.location.search}`
      setUsuario(null)
      setSesionExpirada(true)
      navigate('/ingresar', { replace: true, state: { desde } })
    })
    return () => registrarManejadorNoAutenticado(null)
  }, [navigate])

  const ingresar = useCallback(async (correo: string, contrasena: string) => {
    const respuesta = await login(correo, contrasena)
    if (!respuesta.autenticado || !respuesta.usuario) {
      throw new ApiError(401, 'Credenciales inválidas', 'Correo o contraseña incorrectos.')
    }
    setUsuario(respuesta.usuario)
    setSesionExpirada(false)
    return respuesta.usuario
  }, [])

  const salir = useCallback(async () => {
    try {
      await logout()
    } catch {
      // Aunque el servidor no responda, se limpia la sesión local.
    }
    setUsuario(null)
    setSesionExpirada(false)
    navigate('/ingresar', { replace: true })
  }, [navigate])

  const valor = useMemo<ValorSesion>(
    () => ({ cargando, usuario, sesionExpirada, ingresar, salir }),
    [cargando, usuario, sesionExpirada, ingresar, salir],
  )

  return <ContextoSesion.Provider value={valor}>{children}</ContextoSesion.Provider>
}
