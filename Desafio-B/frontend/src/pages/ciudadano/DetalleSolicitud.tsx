import { CreditCard, RefreshCw } from 'lucide-react'
import { useCallback } from 'react'
import { Link, useLocation, useParams } from 'react-router'
import { detalleSolicitud, urlAnexoCiudadano } from '../../api/servicios'
import type { DetalleSolicitud as Detalle } from '../../api/tipos'
import { useDatos } from '../../api/useDatos'
import { Alerta } from '../../components/Alerta'
import { Cargando } from '../../components/Cargando'
import { DatosSolicitud } from '../../components/DatosSolicitud'
import { EncabezadoSolicitud } from '../../components/EncabezadoSolicitud'
import { LineaTiempo } from '../../components/LineaTiempo'
import { ListaAnexos } from '../../components/ListaAnexos'
import { Seccion } from '../../components/Seccion'
import { TarjetaPago } from '../../components/TarjetaPago'

function leerRadicadoNuevo(estado: unknown): string | null {
  if (typeof estado === 'object' && estado !== null && 'radicadoNuevo' in estado) {
    const { radicadoNuevo } = estado
    return typeof radicadoNuevo === 'string' ? radicadoNuevo : null
  }
  return null
}

function urlPasarela(detalle: Detalle): string {
  const parametros = new URLSearchParams({
    referencia: detalle.liquidacion.referencia,
    valor: String(detalle.liquidacion.valor),
    radicado: detalle.radicado,
  })
  return `/pasarela-simulada?${parametros.toString()}`
}

export function DetalleSolicitud() {
  const { radicado = '' } = useParams()
  const location = useLocation()
  const radicadoNuevo = leerRadicadoNuevo(location.state)
  const cargar = useCallback(() => detalleSolicitud(radicado), [radicado])
  const { estado, recargar } = useDatos(cargar)

  if (estado.tipo === 'cargando') return <Cargando texto="Cargando la solicitud…" />

  if (estado.tipo === 'error') {
    return (
      <div className="mx-auto max-w-2xl space-y-4">
        {estado.error.status === 404 ? (
          <Alerta tipo="aviso" titulo="No encontramos una solicitud con ese radicado en su cuenta.">
            Verifique el número de radicado o consulte la lista de sus solicitudes.
          </Alerta>
        ) : (
          <Alerta
            tipo="error"
            titulo="No fue posible cargar la solicitud"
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
        <Link to="/ciudadano/solicitudes" className="boton boton-secundario">
          Ir a mis solicitudes
        </Link>
      </div>
    )
  }

  const detalle = estado.datos
  const { liquidacion } = detalle

  return (
    <div className="space-y-6">
      {radicadoNuevo === detalle.radicado && (
        <Alerta tipo="exito" titulo="¡Su solicitud fue radicada!">
          Su número de radicado es{' '}
          <strong className="font-mono text-base">{detalle.radicado}</strong>. Guárdelo para consultar el
          estado de su trámite.
        </Alerta>
      )}

      <EncabezadoSolicitud detalle={detalle} volverA="/ciudadano/solicitudes" textoVolver="Volver a mis solicitudes" />

      {detalle.estado === 'RECHAZADA' && detalle.motivoRechazo && (
        <Alerta tipo="error" titulo="Motivo del rechazo">
          <p className="whitespace-pre-wrap">{detalle.motivoRechazo}</p>
        </Alerta>
      )}

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <Seccion titulo="Datos de la solicitud" id="titulo-datos">
            <DatosSolicitud detalle={detalle} />
          </Seccion>
          <Seccion titulo="Anexos" id="titulo-anexos">
            <ListaAnexos
              anexos={detalle.anexos}
              urlAnexo={(anexoId) => urlAnexoCiudadano(detalle.radicado, anexoId)}
            />
          </Seccion>
          <Seccion titulo="Historial de actuaciones" id="titulo-historial">
            <LineaTiempo actuaciones={detalle.actuaciones} />
          </Seccion>
        </div>
        <div className="space-y-6">
          <TarjetaPago liquidacion={liquidacion}>
            {liquidacion.puedePagar && (
              <Link to={urlPasarela(detalle)} className="boton boton-primario w-full">
                <CreditCard aria-hidden="true" className="size-4" />
                Pagar en la pasarela simulada
              </Link>
            )}
            {!liquidacion.puedePagar && liquidacion.estado === 'PENDIENTE' && detalle.estado === 'RECHAZADA' && (
              <p className="text-sm text-slate-600">La solicitud fue rechazada; no es posible pagarla.</p>
            )}
          </TarjetaPago>
          <button type="button" onClick={recargar} className="boton boton-secundario w-full">
            <RefreshCw aria-hidden="true" className="size-4" />
            Actualizar estado
          </button>
        </div>
      </div>
    </div>
  )
}
