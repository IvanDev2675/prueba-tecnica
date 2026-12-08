import { CircleCheck, CircleX, Lock, LoaderCircle, Play, RefreshCw } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { aApiError } from '../../api/cliente'
import { transicion } from '../../api/servicios'
import type { AccionTransicion, DetalleSolicitud } from '../../api/tipos'
import { Alerta } from '../../components/Alerta'
import { Campo } from '../../components/Campo'
import { PagoBadge } from '../../components/PagoBadge'
import { etiquetaEstado } from '../../formato'

export const MOTIVO_MIN = 10
export const TEXTO_MAX = 500
export const MENSAJE_MOTIVO = 'El motivo del rechazo debe tener entre 10 y 500 caracteres.'
export const MENSAJE_OBSERVACION = 'La observación puede tener máximo 500 caracteres.'
export const MENSAJE_CONFLICTO = 'La solicitud cambió de estado o la transición no está permitida.'

interface Props {
  detalle: DetalleSolicitud
  onActualizada: (detalle: DetalleSolicitud, accion: AccionTransicion) => void
  onRecargar: () => void
}

function Contador({ texto }: { texto: string }) {
  return (
    <span>
      {texto.trim().length}/{TEXTO_MAX}
    </span>
  )
}

function BotonAccion({
  onClick,
  enviando,
  deshabilitado,
  clase,
  icono,
  children,
}: {
  onClick: () => void
  enviando: boolean
  deshabilitado: boolean
  clase: string
  icono: ReactNode
  children: ReactNode
}) {
  return (
    <button type="button" onClick={onClick} disabled={deshabilitado} className={`boton w-full ${clase}`}>
      {enviando ? <LoaderCircle aria-hidden="true" className="size-4 animate-spin" /> : icono}
      {children}
    </button>
  )
}

export function PanelAcciones({ detalle, onActualizada, onRecargar }: Props) {
  const [observacion, setObservacion] = useState('')
  const [motivo, setMotivo] = useState('')
  const [errorObservacion, setErrorObservacion] = useState<string | undefined>()
  const [errorMotivo, setErrorMotivo] = useState<string | undefined>()
  const [enviando, setEnviando] = useState<AccionTransicion | null>(null)
  const [conflicto, setConflicto] = useState<string | null>(null)
  const [errorGeneral, setErrorGeneral] = useState<string | null>(null)

  const pagada = detalle.liquidacion.estado === 'PAGADA'
  const final = detalle.estado === 'APROBADA' || detalle.estado === 'RECHAZADA'

  const ejecutar = async (accion: AccionTransicion) => {
    setConflicto(null)
    setErrorGeneral(null)

    const esRechazo = accion === 'RECHAZAR'
    const texto = (esRechazo ? motivo : observacion).trim()
    if (esRechazo) {
      if (texto.length < MOTIVO_MIN || texto.length > TEXTO_MAX) {
        setErrorMotivo(MENSAJE_MOTIVO)
        document.getElementById('motivo-rechazo')?.focus()
        return
      }
      setErrorMotivo(undefined)
    } else {
      if (texto.length > TEXTO_MAX) {
        setErrorObservacion(MENSAJE_OBSERVACION)
        document.getElementById('observacion')?.focus()
        return
      }
      setErrorObservacion(undefined)
    }

    setEnviando(accion)
    try {
      const actualizado = await transicion(detalle.radicado, {
        accion,
        estadoEsperado: detalle.estado,
        observacion: texto || null,
      })
      setEnviando(null)
      onActualizada(actualizado, accion)
    } catch (error) {
      const apiError = aApiError(error)
      setEnviando(null)
      if (apiError.status === 409) {
        setConflicto(apiError.detail)
      } else if (apiError.status === 400 && apiError.errores.length > 0) {
        const mensajes = apiError.errores.map((e) => e.mensaje).join(' ')
        if (esRechazo) setErrorMotivo(mensajes)
        else setErrorObservacion(mensajes)
      } else {
        setErrorGeneral(apiError.detail)
      }
    }
  }

  const ocupado = enviando !== null

  return (
    <section aria-labelledby="titulo-acciones" className="tarjeta p-5">
      <h2 id="titulo-acciones" className="text-base font-semibold text-slate-900">
        Acciones del funcionario
      </h2>

      <div
        className={`mt-4 rounded-lg border p-3 text-sm ${pagada ? 'border-green-200 bg-green-50' : 'border-slate-200 bg-slate-50'}`}
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="font-medium text-slate-800">Estado del pago</span>
          <PagoBadge estado={detalle.liquidacion.estado} />
        </div>
        <p className="mt-1 text-xs text-slate-600">
          {pagada ? 'Pago verificado' : 'Pago pendiente'}. El estado del pago no condiciona la aprobación ni
          el rechazo.
        </p>
      </div>

      <div className="mt-4 space-y-4">
        {conflicto !== null && (
          <Alerta
            tipo="error"
            titulo={MENSAJE_CONFLICTO}
            acciones={
              <button type="button" onClick={onRecargar} className="boton boton-secundario">
                <RefreshCw aria-hidden="true" className="size-4" />
                Recargar
              </button>
            }
          >
            {conflicto}
          </Alerta>
        )}
        {errorGeneral && <Alerta tipo="error">{errorGeneral}</Alerta>}

        {final && (
          <Alerta tipo="info" titulo="La solicitud está en un estado final.">
            No admite más cambios de estado.
          </Alerta>
        )}

        {detalle.estado === 'RADICADA' && (
          <>
            <Campo
              id="observacion"
              etiqueta="Observación (opcional)"
              error={errorObservacion}
              ayuda={<Contador texto={observacion} />}
            >
              {(control) => (
                <textarea
                  {...control}
                  rows={3}
                  maxLength={TEXTO_MAX}
                  className="entrada resize-y"
                  value={observacion}
                  onChange={(e) => setObservacion(e.target.value)}
                />
              )}
            </Campo>
            <BotonAccion
              onClick={() => ejecutar('INICIAR_REVISION')}
              enviando={enviando === 'INICIAR_REVISION'}
              deshabilitado={ocupado}
              clase="boton-primario"
              icono={<Play aria-hidden="true" className="size-4" />}
            >
              Iniciar revisión
            </BotonAccion>
          </>
        )}

        {detalle.estado === 'EN_REVISION' && (
          <>
            <div className="space-y-3">
              <Campo
                id="observacion"
                etiqueta="Observación para aprobar (opcional)"
                error={errorObservacion}
                ayuda={<Contador texto={observacion} />}
              >
                {(control) => (
                  <textarea
                    {...control}
                    rows={3}
                    maxLength={TEXTO_MAX}
                    className="entrada resize-y"
                    value={observacion}
                    onChange={(e) => setObservacion(e.target.value)}
                  />
                )}
              </Campo>
              <BotonAccion
                onClick={() => ejecutar('APROBAR')}
                enviando={enviando === 'APROBAR'}
                deshabilitado={ocupado}
                clase="boton-exito"
                icono={<CircleCheck aria-hidden="true" className="size-4" />}
              >
                Aprobar
              </BotonAccion>
            </div>
            <div className="space-y-3 border-t border-slate-200 pt-4">
              <Campo
                id="motivo-rechazo"
                etiqueta="Motivo del rechazo"
                requerido
                error={errorMotivo}
                ayuda={
                  <span className="flex justify-between gap-2">
                    <span>Obligatorio para rechazar: entre 10 y 500 caracteres. El ciudadano lo verá.</span>
                    <Contador texto={motivo} />
                  </span>
                }
              >
                {(control) => (
                  <textarea
                    {...control}
                    rows={3}
                    maxLength={TEXTO_MAX}
                    className="entrada resize-y"
                    value={motivo}
                    onChange={(e) => {
                      setMotivo(e.target.value)
                      if (errorMotivo) setErrorMotivo(undefined)
                    }}
                  />
                )}
              </Campo>
              <BotonAccion
                onClick={() => ejecutar('RECHAZAR')}
                enviando={enviando === 'RECHAZAR'}
                deshabilitado={ocupado}
                clase="boton-peligro"
                icono={<CircleX aria-hidden="true" className="size-4" />}
              >
                Rechazar
              </BotonAccion>
            </div>
          </>
        )}

        {!final && (
          <p className="flex items-start gap-1.5 text-xs text-slate-500">
            <Lock aria-hidden="true" className="mt-0.5 size-3.5 shrink-0" />
            El servidor valida la transición y que la solicitud siga en estado “{etiquetaEstado[detalle.estado]}”.
          </p>
        )}
      </div>
    </section>
  )
}
