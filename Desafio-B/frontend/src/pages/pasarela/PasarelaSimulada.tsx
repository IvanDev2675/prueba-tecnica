import { ArrowLeft, CreditCard, LoaderCircle, Repeat, ShieldCheck, ThumbsDown, ThumbsUp, TriangleAlert } from 'lucide-react'
import { useEffect, useState, type ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router'
import { aApiError } from '../../api/cliente'
import { reenviarConfirmacion, simularPago } from '../../api/servicios'
import type { RespuestaSimulador, ResultadoPasarela } from '../../api/tipos'
import { Alerta } from '../../components/Alerta'
import { FranjaDemo } from '../../components/FranjaDemo'
import { etiquetaResultadoConfirmacion, etiquetaResultadoPasarela, formatearDinero } from '../../formato'

type Operacion = ResultadoPasarela | 'REENVIO'

function FilaDato({ termino, children }: { termino: string; children: ReactNode }) {
  return (
    <div className="flex flex-wrap justify-between gap-x-4 gap-y-0.5 py-1.5">
      <dt className="text-slate-500">{termino}</dt>
      <dd className="font-medium break-all text-slate-900">{children}</dd>
    </div>
  )
}

function RespuestaPortal({ titulo, respuesta, resaltarDuplicado }: {
  titulo: string
  respuesta: RespuestaSimulador
  resaltarDuplicado: boolean
}) {
  const portal = respuesta.respuestaPortal
  const exitoHttp = respuesta.estadoHttpPortal >= 200 && respuesta.estadoHttpPortal < 300
  return (
    <section aria-label={titulo} className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
      <h3 className="text-sm font-semibold text-violet-900">{titulo}</h3>
      <dl className="mt-2 divide-y divide-slate-100 text-sm">
        <FilaDato termino="transaccionId">
          <span className="font-mono">{respuesta.transaccionId}</span>
        </FilaDato>
        <FilaDato termino="estadoHttpPortal">
          <span className={exitoHttp ? 'text-green-700' : 'text-red-700'}>{respuesta.estadoHttpPortal}</span>
        </FilaDato>
        <FilaDato termino="resultado">
          {portal ? etiquetaResultadoConfirmacion[portal.resultado] : 'Sin respuesta del portal'}
        </FilaDato>
        <FilaDato termino="duplicada">{portal ? (portal.duplicada ? 'sí' : 'no') : '—'}</FilaDato>
        {portal?.motivoNovedad && <FilaDato termino="motivoNovedad">{portal.motivoNovedad}</FilaDato>}
      </dl>
      {resaltarDuplicado && portal?.duplicada && (
        <p className="mt-3 flex items-start gap-2 rounded-lg border border-green-300 bg-green-50 p-3 text-sm font-semibold text-green-900">
          <ShieldCheck aria-hidden="true" className="mt-0.5 size-5 shrink-0" />
          duplicada: sí — el portal no creó un segundo pago
        </p>
      )}
    </section>
  )
}

export function PasarelaSimulada() {
  const [parametros] = useSearchParams()
  const referencia = parametros.get('referencia') ?? ''
  const valorTexto = parametros.get('valor') ?? ''
  const radicado = parametros.get('radicado') ?? ''
  const valor = Number(valorTexto)
  const datosValidos = referencia !== '' && valorTexto !== '' && Number.isFinite(valor) && valor > 0

  const [primera, setPrimera] = useState<RespuestaSimulador | null>(null)
  const [resultadoEnviado, setResultadoEnviado] = useState<ResultadoPasarela | null>(null)
  const [reenvios, setReenvios] = useState<RespuestaSimulador[]>([])
  const [procesando, setProcesando] = useState<Operacion | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [])

  const pagar = async (resultado: ResultadoPasarela) => {
    setProcesando(resultado)
    setError(null)
    try {
      const respuesta = await simularPago({ referencia, valor, resultado })
      setPrimera(respuesta)
      setResultadoEnviado(resultado)
      setReenvios([])
    } catch (e) {
      setError(aApiError(e).detail)
    } finally {
      setProcesando(null)
    }
  }

  const reenviar = async () => {
    if (!primera) return
    setProcesando('REENVIO')
    setError(null)
    try {
      const respuesta = await reenviarConfirmacion(primera.transaccionId)
      setReenvios((actuales) => [...actuales, respuesta])
    } catch (e) {
      setError(aApiError(e).detail)
    } finally {
      setProcesando(null)
    }
  }

  const pagoAprobadoEnviado = primera !== null && resultadoEnviado === 'APROBADA'
  const rutaVolver = radicado
    ? `/ciudadano/solicitudes/${encodeURIComponent(radicado)}`
    : '/ciudadano/solicitudes'

  return (
    <div className="flex min-h-screen flex-col bg-zinc-100">
      <FranjaDemo />
      <header className="bg-violet-900 text-white">
        <div className="mx-auto flex max-w-3xl items-center gap-3 px-4 py-4">
          <span className="flex size-10 items-center justify-center rounded-full bg-violet-500/40 ring-1 ring-white/30">
            <CreditCard aria-hidden="true" className="size-5" />
          </span>
          <div>
            <p className="text-xs tracking-widest text-violet-200 uppercase">PagoSim · Demo</p>
            <p className="text-lg leading-tight font-bold">Pasarela de pagos SIMULADA</p>
          </div>
        </div>
      </header>

      <main className="mx-auto w-full max-w-3xl flex-1 space-y-6 px-4 py-8">
        <h1 className="sr-only">Pasarela de pagos SIMULADA</h1>
        <div
          role="note"
          className="flex items-start gap-3 rounded-xl border-2 border-dashed border-violet-400 bg-violet-50 p-4 text-sm text-violet-950"
        >
          <TriangleAlert aria-hidden="true" className="mt-0.5 size-5 shrink-0 text-violet-700" />
          <p>
            <strong>No es una pasarela real. Solo para demostración.</strong> No ingrese datos de tarjetas ni
            datos bancarios. La pasarela simulada notifica el resultado al portal de forma independiente al
            navegador.
          </p>
        </div>

        {!datosValidos ? (
          <Alerta tipo="error" titulo="Faltan los datos del pago">
            Abra la pasarela desde el detalle de una solicitud con pago pendiente.
          </Alerta>
        ) : (
          <section aria-labelledby="titulo-orden" className="rounded-2xl border border-zinc-200 bg-white p-6 shadow-md">
            <h2 id="titulo-orden" className="text-base font-semibold text-zinc-900">
              Resumen del pago
            </h2>
            <dl className="mt-3 divide-y divide-zinc-100 text-sm">
              <FilaDato termino="Comercio">Alcaldía de Mosquera (ficticio)</FilaDato>
              <FilaDato termino="Referencia">
                <span className="font-mono">{referencia}</span>
              </FilaDato>
              {radicado && (
                <FilaDato termino="Radicado">
                  <span className="font-mono">{radicado}</span>
                </FilaDato>
              )}
              <FilaDato termino="Valor">
                <span className="text-xl font-bold text-violet-900">{formatearDinero(valor)}</span>
              </FilaDato>
            </dl>

            <div className="mt-6 grid gap-3 sm:grid-cols-2">
              <button
                type="button"
                onClick={() => pagar('APROBADA')}
                disabled={procesando !== null || pagoAprobadoEnviado}
                className="boton bg-violet-700 text-white shadow-sm hover:bg-violet-800 disabled:hover:bg-violet-700"
              >
                {procesando === 'APROBADA' ? (
                  <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
                ) : (
                  <ThumbsUp aria-hidden="true" className="size-4" />
                )}
                Aprobar pago
              </button>
              <button
                type="button"
                onClick={() => pagar('RECHAZADA')}
                disabled={procesando !== null || pagoAprobadoEnviado}
                className="boton border border-zinc-300 bg-zinc-50 text-zinc-800 hover:bg-zinc-100"
              >
                {procesando === 'RECHAZADA' ? (
                  <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
                ) : (
                  <ThumbsDown aria-hidden="true" className="size-4" />
                )}
                Rechazar pago
              </button>
            </div>
            {pagoAprobadoEnviado && (
              <p className="mt-2 text-xs text-zinc-500">El pago aprobado ya fue notificado al portal.</p>
            )}
          </section>
        )}

        {error && <Alerta tipo="error" titulo="La pasarela simulada no pudo completar la operación">{error}</Alerta>}

        {primera && resultadoEnviado && (
          <section aria-labelledby="titulo-resultado" className="space-y-4">
            <h2 id="titulo-resultado" className="text-base font-semibold text-zinc-900">
              Notificación al portal
            </h2>
            <p className="text-sm text-zinc-600">
              Resultado enviado por la pasarela: <strong>{etiquetaResultadoPasarela[resultadoEnviado]}</strong>
            </p>
            <div aria-live="polite" className="space-y-4">
              <RespuestaPortal titulo="Primera notificación" respuesta={primera} resaltarDuplicado={false} />
              {reenvios.map((respuesta, indice) => (
                <RespuestaPortal
                  key={indice}
                  titulo={`Reenvío n.º ${indice + 1} de la misma confirmación`}
                  respuesta={respuesta}
                  resaltarDuplicado
                />
              ))}
            </div>
            <button
              type="button"
              onClick={reenviar}
              disabled={procesando !== null}
              className="boton w-full border border-violet-300 bg-white text-violet-900 hover:bg-violet-50"
            >
              {procesando === 'REENVIO' ? (
                <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
              ) : (
                <Repeat aria-hidden="true" className="size-4" />
              )}
              Reenviar la misma confirmación (prueba de duplicado)
            </button>
          </section>
        )}

        <Link to={rutaVolver} className="inline-flex items-center gap-1 text-sm font-medium text-violet-800 hover:underline">
          <ArrowLeft aria-hidden="true" className="size-4" />
          Volver a la solicitud
        </Link>
      </main>
    </div>
  )
}
