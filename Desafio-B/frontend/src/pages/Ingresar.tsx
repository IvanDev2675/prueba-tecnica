import { KeyRound, LoaderCircle, LogIn, UserRound } from 'lucide-react'
import { useRef, useState, type FormEvent } from 'react'
import { Navigate, useLocation } from 'react-router'
import { aApiError } from '../api/cliente'
import { rutaInicio, rutaPermitida } from '../auth/rutas'
import { useSesion } from '../auth/useSesion'
import { Alerta } from '../components/Alerta'
import { Campo } from '../components/Campo'
import { Cargando } from '../components/Cargando'

const CONTRASENA_DEMO = 'Demo2026*'

const CUENTAS_DEMO = [
  { correo: 'ana.demo@demo.mosquera.test', descripcion: 'Ciudadana · 2 predios' },
  { correo: 'bruno.demo@demo.mosquera.test', descripcion: 'Ciudadano · 1 predio' },
  { correo: 'laura.funcionaria@demo.mosquera.test', descripcion: 'Funcionaria de la Alcaldía' },
] as const

function leerDesde(estado: unknown): string | null {
  if (typeof estado === 'object' && estado !== null && 'desde' in estado) {
    const { desde } = estado
    return typeof desde === 'string' ? desde : null
  }
  return null
}

interface ErroresIngreso {
  correo?: string
  contrasena?: string
}

export function Ingresar() {
  const { cargando, usuario, sesionExpirada, ingresar } = useSesion()
  const location = useLocation()
  const desde = leerDesde(location.state)
  const botonIngresar = useRef<HTMLButtonElement>(null)

  const [correo, setCorreo] = useState('')
  const [contrasena, setContrasena] = useState('')
  const [errores, setErrores] = useState<ErroresIngreso>({})
  const [errorGeneral, setErrorGeneral] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  if (cargando) return <Cargando texto="Verificando la sesión…" />
  if (usuario) {
    const destino = desde && rutaPermitida(desde, usuario.rol) ? desde : rutaInicio(usuario.rol)
    return <Navigate to={destino} replace />
  }

  const usarCuenta = (correoDemo: string) => {
    setCorreo(correoDemo)
    setContrasena(CONTRASENA_DEMO)
    setErrores({})
    setErrorGeneral(null)
    botonIngresar.current?.focus()
  }

  const enviar = async (evento: FormEvent<HTMLFormElement>) => {
    evento.preventDefault()
    const nuevosErrores: ErroresIngreso = {}
    if (!correo.trim()) nuevosErrores.correo = 'Escriba su correo.'
    if (!contrasena) nuevosErrores.contrasena = 'Escriba su contraseña.'
    setErrores(nuevosErrores)
    setErrorGeneral(null)
    if (nuevosErrores.correo || nuevosErrores.contrasena) return

    setEnviando(true)
    try {
      await ingresar(correo.trim(), contrasena)
    } catch (error) {
      const apiError = aApiError(error)
      setErrorGeneral(
        apiError.status === 401
          ? 'Correo o contraseña incorrectos.'
          : apiError.status === 0
            ? apiError.detail
            : 'No fue posible ingresar en este momento. Intente de nuevo.',
      )
      setEnviando(false)
    }
  }

  return (
    <div className="mx-auto grid max-w-5xl gap-6 lg:grid-cols-5">
      <section aria-labelledby="titulo-ingresar" className="tarjeta p-6 sm:p-8 lg:col-span-3">
        <h1 id="titulo-ingresar" className="text-2xl font-bold text-slate-900">
          Ingresar al portal
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          Radique y consulte solicitudes de permiso para modificar su predio.
        </p>

        <div className="mt-6 space-y-4">
          {sesionExpirada && !errorGeneral && (
            <Alerta tipo="aviso" titulo="Su sesión terminó">
              Ingrese de nuevo para continuar.
            </Alerta>
          )}
          {errorGeneral && <Alerta tipo="error">{errorGeneral}</Alerta>}
        </div>

        <form onSubmit={enviar} noValidate className="mt-4 space-y-5">
          <Campo id="correo" etiqueta="Correo electrónico" error={errores.correo} requerido>
            {(control) => (
              <input
                {...control}
                type="email"
                name="correo"
                autoComplete="username"
                className="entrada"
                value={correo}
                onChange={(e) => setCorreo(e.target.value)}
              />
            )}
          </Campo>
          <Campo id="contrasena" etiqueta="Contraseña" error={errores.contrasena} requerido>
            {(control) => (
              <input
                {...control}
                type="password"
                name="contrasena"
                autoComplete="current-password"
                className="entrada"
                value={contrasena}
                onChange={(e) => setContrasena(e.target.value)}
              />
            )}
          </Campo>
          <button ref={botonIngresar} type="submit" disabled={enviando} className="boton boton-primario w-full">
            {enviando ? (
              <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
            ) : (
              <LogIn aria-hidden="true" className="size-4" />
            )}
            {enviando ? 'Ingresando…' : 'Ingresar'}
          </button>
        </form>
      </section>

      <aside aria-labelledby="titulo-cuentas" className="tarjeta border-amber-200 bg-amber-50/60 p-6 lg:col-span-2">
        <h2 id="titulo-cuentas" className="flex items-center gap-2 text-base font-semibold text-slate-900">
          <KeyRound aria-hidden="true" className="size-5 text-amber-700" />
          Cuentas de demostración
        </h2>
        <p className="mt-1 text-sm text-slate-600">
          Contraseña de todas: <code className="rounded bg-white px-1.5 py-0.5 font-mono text-slate-900">{CONTRASENA_DEMO}</code>
        </p>
        <ul className="mt-4 space-y-3">
          {CUENTAS_DEMO.map((cuenta) => (
            <li key={cuenta.correo} className="rounded-lg border border-slate-200 bg-white p-3">
              <div className="flex items-start gap-2">
                <UserRound aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-slate-500" />
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-slate-900">{cuenta.descripcion}</p>
                  <p className="mt-0.5 font-mono text-xs break-all text-slate-700">{cuenta.correo}</p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => usarCuenta(cuenta.correo)}
                aria-label={`Usar esta cuenta: ${cuenta.correo}`}
                className="boton boton-secundario mt-3 w-full py-1.5"
              >
                Usar esta cuenta
              </button>
            </li>
          ))}
        </ul>
      </aside>
    </div>
  )
}
