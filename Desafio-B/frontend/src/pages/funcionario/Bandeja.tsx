import { Inbox, RefreshCw } from 'lucide-react'
import { useCallback } from 'react'
import { useSearchParams } from 'react-router'
import { bandeja } from '../../api/servicios'
import { ESTADOS_SOLICITUD, type EstadoSolicitud } from '../../api/tipos'
import { useDatos } from '../../api/useDatos'
import { Alerta } from '../../components/Alerta'
import { Cargando } from '../../components/Cargando'
import { TablaSolicitudes } from '../../components/TablaSolicitudes'
import { etiquetaEstado } from '../../formato'

const rutaDetalle = (radicado: string) => `/funcionario/solicitudes/${encodeURIComponent(radicado)}`

function leerEstado(valor: string | null): EstadoSolicitud | undefined {
  return ESTADOS_SOLICITUD.find((estado) => estado === valor)
}

export function Bandeja() {
  const [parametros, setParametros] = useSearchParams()
  const filtro = leerEstado(parametros.get('estado'))
  const cargar = useCallback(() => bandeja(filtro), [filtro])
  const { estado, recargar } = useDatos(cargar)

  const opciones: { valor: EstadoSolicitud | undefined; texto: string }[] = [
    { valor: undefined, texto: 'Todas' },
    ...ESTADOS_SOLICITUD.map((valor) => ({ valor, texto: etiquetaEstado[valor] })),
  ]

  const filtrar = (valor: EstadoSolicitud | undefined) => {
    setParametros(valor ? { estado: valor } : {}, { replace: true })
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Bandeja de solicitudes</h1>
          <p className="mt-1 text-sm text-slate-600">
            Solicitudes de todos los ciudadanos, de la más antigua a la más reciente.
          </p>
        </div>
        <button type="button" onClick={recargar} className="boton boton-secundario">
          <RefreshCw aria-hidden="true" className="size-4" />
          Actualizar
        </button>
      </div>

      <div role="group" aria-label="Filtrar por estado" className="flex flex-wrap gap-2">
        {opciones.map((opcion) => {
          const activa = opcion.valor === filtro
          return (
            <button
              key={opcion.texto}
              type="button"
              aria-pressed={activa}
              onClick={() => filtrar(opcion.valor)}
              className={`rounded-full px-4 py-1.5 text-sm font-medium ring-1 transition-colors ring-inset ${
                activa
                  ? 'bg-primario-700 text-white ring-primario-700'
                  : 'bg-white text-slate-700 ring-slate-300 hover:bg-slate-50'
              }`}
            >
              {opcion.texto}
            </button>
          )
        })}
      </div>

      {estado.tipo === 'cargando' && <Cargando texto="Cargando la bandeja…" />}

      {estado.tipo === 'error' && (
        <Alerta
          tipo="error"
          titulo="No fue posible cargar la bandeja"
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
          <Inbox aria-hidden="true" className="mx-auto size-12 text-slate-300" />
          <p className="mt-4 font-semibold text-slate-900">
            {filtro
              ? `No hay solicitudes en estado ${etiquetaEstado[filtro]}.`
              : 'No hay solicitudes radicadas.'}
          </p>
        </div>
      )}

      {estado.tipo === 'listo' && estado.datos.length > 0 && (
        <>
          <p aria-live="polite" className="text-sm text-slate-600">
            {estado.datos.length === 1 ? '1 solicitud' : `${estado.datos.length} solicitudes`}
            {filtro && ` en estado ${etiquetaEstado[filtro]}`}
          </p>
          <TablaSolicitudes
            solicitudes={estado.datos}
            rutaDetalle={rutaDetalle}
            descripcion="Bandeja de solicitudes"
            conSolicitante
          />
        </>
      )}
    </div>
  )
}
