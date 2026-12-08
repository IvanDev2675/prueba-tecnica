import { FolderOpen, Plus, RefreshCw, Search, X } from 'lucide-react'
import { useCallback, useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { misSolicitudes } from '../../api/servicios'
import { useDatos } from '../../api/useDatos'
import { Alerta } from '../../components/Alerta'
import { Cargando } from '../../components/Cargando'
import { TablaSolicitudes } from '../../components/TablaSolicitudes'

const rutaDetalle = (radicado: string) => `/ciudadano/solicitudes/${encodeURIComponent(radicado)}`

export function MisSolicitudes() {
  const [texto, setTexto] = useState('')
  const [filtro, setFiltro] = useState('')
  const cargar = useCallback(() => misSolicitudes(filtro || undefined), [filtro])
  const { estado, recargar } = useDatos(cargar)

  const buscar = (evento: FormEvent<HTMLFormElement>) => {
    evento.preventDefault()
    const radicado = texto.trim().toUpperCase()
    setTexto(radicado)
    if (radicado === filtro) recargar()
    else setFiltro(radicado)
  }

  const limpiar = () => {
    setTexto('')
    setFiltro('')
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Mis solicitudes</h1>
          <p className="mt-1 text-sm text-slate-600">
            Consulte el estado de sus solicitudes de permiso, de la más reciente a la más antigua.
          </p>
        </div>
        <Link to="/ciudadano/solicitudes/nueva" className="boton boton-primario">
          <Plus aria-hidden="true" className="size-4" />
          Nueva solicitud
        </Link>
      </div>

      <form onSubmit={buscar} role="search" className="tarjeta flex flex-wrap items-end gap-3 p-4">
        <div className="min-w-0 flex-1 basis-56">
          <label htmlFor="buscar-radicado" className="block text-sm font-medium text-slate-800">
            Buscar por radicado
          </label>
          <input
            id="buscar-radicado"
            type="search"
            className="entrada mt-1.5 font-mono"
            placeholder="MOS-2026-000001"
            value={texto}
            onChange={(e) => setTexto(e.target.value)}
            aria-describedby="buscar-radicado-ayuda"
          />
          <p id="buscar-radicado-ayuda" className="mt-1 text-xs text-slate-500">
            Escriba el radicado completo; la búsqueda es exacta.
          </p>
        </div>
        <div className="flex gap-2 pb-5">
          <button type="submit" className="boton boton-secundario">
            <Search aria-hidden="true" className="size-4" />
            Buscar
          </button>
          {filtro && (
            <button type="button" onClick={limpiar} className="boton boton-secundario">
              <X aria-hidden="true" className="size-4" />
              Limpiar
            </button>
          )}
        </div>
      </form>

      {estado.tipo === 'cargando' && <Cargando texto="Cargando sus solicitudes…" />}

      {estado.tipo === 'error' && (
        <Alerta
          tipo="error"
          titulo="No fue posible cargar sus solicitudes"
          acciones={
            <button type="button" onClick={recargar} className="boton boton-secundario">
              <RefreshCw aria-hidden="true" className="size-4" />
              Reintentar
            </button>
          }
        >
          {estado.error.detail}
        </Alerta>
      )}

      {estado.tipo === 'listo' && estado.datos.length === 0 && (
        <div role="status" aria-live="polite" className="tarjeta px-6 py-12 text-center">
          <FolderOpen aria-hidden="true" className="mx-auto size-12 text-slate-300" />
          {filtro ? (
            <>
              <p className="mt-4 font-semibold text-slate-900">
                No encontramos una solicitud con el radicado <span className="font-mono">{filtro}</span> en su
                cuenta.
              </p>
              <p className="mt-1 text-sm text-slate-600">Verifique el número e intente de nuevo.</p>
            </>
          ) : (
            <>
              <p className="mt-4 font-semibold text-slate-900">Aún no ha radicado solicitudes.</p>
              <p className="mt-1 text-sm text-slate-600">
                Cuando radique una solicitud, aquí podrá consultar su estado y su historial.
              </p>
              <Link to="/ciudadano/solicitudes/nueva" className="boton boton-primario mt-6">
                <Plus aria-hidden="true" className="size-4" />
                Radicar mi primera solicitud
              </Link>
            </>
          )}
        </div>
      )}

      {estado.tipo === 'listo' && estado.datos.length > 0 && (
        <>
          <p aria-live="polite" className="text-sm text-slate-600">
            {estado.datos.length === 1 ? '1 solicitud' : `${estado.datos.length} solicitudes`}
          </p>
          <TablaSolicitudes
            solicitudes={estado.datos}
            rutaDetalle={rutaDetalle}
            descripcion="Mis solicitudes radicadas"
          />
        </>
      )}
    </div>
  )
}
