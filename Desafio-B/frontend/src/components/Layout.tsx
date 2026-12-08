import { Landmark, LoaderCircle, LogOut } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, Outlet, useLocation } from 'react-router'
import type { Rol } from '../api/tipos'
import { useSesion } from '../auth/useSesion'
import { etiquetaRol } from '../formato'
import { FranjaDemo } from './FranjaDemo'

interface EnlaceNavegacion {
  a: string
  texto: string
  activo: (ruta: string) => boolean
}

function enlacesPorRol(rol: Rol): EnlaceNavegacion[] {
  if (rol === 'FUNCIONARIO') {
    return [{ a: '/funcionario/bandeja', texto: 'Bandeja de solicitudes', activo: (r) => r.startsWith('/funcionario/') }]
  }
  return [
    {
      a: '/ciudadano/solicitudes',
      texto: 'Mis solicitudes',
      activo: (r) => r.startsWith('/ciudadano/solicitudes') && r !== '/ciudadano/solicitudes/nueva',
    },
    {
      a: '/ciudadano/solicitudes/nueva',
      texto: 'Nueva solicitud',
      activo: (r) => r === '/ciudadano/solicitudes/nueva',
    },
  ]
}

export function Layout() {
  const { usuario, salir } = useSesion()
  const { pathname } = useLocation()
  const [saliendo, setSaliendo] = useState(false)

  // Al cambiar de página se vuelve al inicio, como en una navegación tradicional.
  useEffect(() => {
    window.scrollTo(0, 0)
  }, [pathname])

  const cerrarSesion = async () => {
    setSaliendo(true)
    try {
      await salir()
    } finally {
      setSaliendo(false)
    }
  }

  return (
    <div className="flex min-h-screen flex-col">
      <a
        href="#contenido"
        className="sr-only z-50 rounded-md bg-white px-3 py-2 text-sm font-semibold text-primario-800 focus:not-sr-only focus:absolute focus:top-2 focus:left-2"
      >
        Saltar al contenido
      </a>
      <FranjaDemo />
      <header className="bg-primario-800 text-white shadow">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <Link to="/" className="flex min-w-0 items-center gap-3 rounded-md">
            <span className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-white/10 ring-1 ring-white/25">
              <Landmark aria-hidden="true" className="size-6" />
            </span>
            <span className="min-w-0">
              <span className="block text-sm leading-tight font-bold sm:text-base">
                Alcaldía de Mosquera · Portal de trámites{' '}
                <span className="font-normal text-primario-200">(ficticio)</span>
              </span>
              <span className="block text-xs text-primario-200">Permisos de modificación de predios</span>
            </span>
          </Link>
          {usuario && (
            <div className="ml-auto flex items-center gap-3">
              <div className="text-right text-sm leading-tight">
                <p className="font-semibold">{usuario.nombre}</p>
                <p className="text-xs text-primario-200">{etiquetaRol[usuario.rol]}</p>
              </div>
              <button
                type="button"
                onClick={cerrarSesion}
                disabled={saliendo}
                className="boton border border-white/30 bg-white/10 text-white hover:bg-white/20"
              >
                {saliendo ? (
                  <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
                ) : (
                  <LogOut aria-hidden="true" className="size-4" />
                )}
                Cerrar sesión
              </button>
            </div>
          )}
        </div>
        {usuario && (
          <nav aria-label="Navegación principal" className="border-t border-white/10 bg-primario-900/40">
            <ul className="mx-auto flex max-w-6xl gap-1 overflow-x-auto px-4">
              {enlacesPorRol(usuario.rol).map((enlace) => {
                const activo = enlace.activo(pathname)
                return (
                  <li key={enlace.a}>
                    <Link
                      to={enlace.a}
                      aria-current={activo ? 'page' : undefined}
                      className={`block border-b-2 px-3 py-2.5 text-sm font-medium whitespace-nowrap ${
                        activo
                          ? 'border-white text-white'
                          : 'border-transparent text-primario-100 hover:border-white/50 hover:text-white'
                      }`}
                    >
                      {enlace.texto}
                    </Link>
                  </li>
                )
              })}
            </ul>
          </nav>
        )}
      </header>

      <main id="contenido" tabIndex={-1} className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 sm:py-8">
        <Outlet />
      </main>

      <footer className="border-t border-slate-200 bg-white">
        <div className="mx-auto max-w-6xl px-4 py-4 text-xs text-slate-500">
          Prototipo de prueba técnica · Alcaldía de Mosquera (ficticio). Personas, predios, pagos y
          anexos de demostración: no ingrese datos personales ni documentos reales.
        </div>
      </footer>
    </div>
  )
}
