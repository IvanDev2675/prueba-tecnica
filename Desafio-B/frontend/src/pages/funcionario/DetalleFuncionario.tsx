import { RefreshCw } from 'lucide-react'
import { useCallback, useState } from 'react'
import { Link, useParams } from 'react-router'
import { detalleBandeja, urlAnexoBandeja } from '../../api/servicios'
import type { AccionTransicion, DetalleSolicitud } from '../../api/tipos'
import { useDatos } from '../../api/useDatos'
import { Alerta } from '../../components/Alerta'
import { Cargando } from '../../components/Cargando'
import { DatosSolicitud } from '../../components/DatosSolicitud'
import { EncabezadoSolicitud } from '../../components/EncabezadoSolicitud'
import { LineaTiempo } from '../../components/LineaTiempo'
import { ListaAnexos } from '../../components/ListaAnexos'
import { Seccion } from '../../components/Seccion'
import { TarjetaPago } from '../../components/TarjetaPago'
import { etiquetaEstado } from '../../formato'
import { PanelAcciones } from './PanelAcciones'

const textoAccion: Record<AccionTransicion, string> = {
  INICIAR_REVISION: 'Revisión iniciada',
  APROBAR: 'Solicitud aprobada',
  RECHAZAR: 'Solicitud rechazada',
}

export function DetalleFuncionario() {
  const { radicado = '' } = useParams()
  const cargar = useCallback(() => detalleBandeja(radicado), [radicado])
  const { estado, recargar, reemplazar } = useDatos(cargar)
  const [aviso, setAviso] = useState<string | null>(null)

  const alActualizar = useCallback(
    (detalle: DetalleSolicitud, accion: AccionTransicion) => {
      reemplazar(detalle)
      setAviso(`${textoAccion[accion]}. Estado actual: ${etiquetaEstado[detalle.estado]}.`)
    },
    [reemplazar],
  )

  const alRecargar = useCallback(() => {
    setAviso(null)
    recargar()
  }, [recargar])

  if (estado.tipo === 'cargando') return <Cargando texto="Cargando la solicitud…" />

  if (estado.tipo === 'error') {
    return (
      <div className="mx-auto max-w-2xl space-y-4">
        {estado.error.status === 404 ? (
          <Alerta tipo="aviso" titulo="No existe una solicitud con ese radicado.">
            Verifique el número de radicado en la bandeja.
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
        <Link to="/funcionario/bandeja" className="boton boton-secundario">
          Ir a la bandeja
        </Link>
      </div>
    )
  }

  const detalle = estado.datos

  return (
    <div className="space-y-6">
      {aviso && <Alerta tipo="exito">{aviso}</Alerta>}

      <EncabezadoSolicitud detalle={detalle} volverA="/funcionario/bandeja" textoVolver="Volver a la bandeja" />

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
            <ListaAnexos anexos={detalle.anexos} urlAnexo={(anexoId) => urlAnexoBandeja(detalle.radicado, anexoId)} />
          </Seccion>
          <Seccion titulo="Historial de actuaciones" id="titulo-historial">
            <LineaTiempo actuaciones={detalle.actuaciones} />
          </Seccion>
        </div>
        <div className="space-y-6">
          <PanelAcciones
            key={`${detalle.estado}-${detalle.version}`}
            detalle={detalle}
            onActualizada={alActualizar}
            onRecargar={alRecargar}
          />
          <TarjetaPago liquidacion={detalle.liquidacion} />
        </div>
      </div>
    </div>
  )
}
