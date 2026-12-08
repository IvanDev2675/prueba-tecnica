import { ArrowLeft, FileText, LoaderCircle, Paperclip, RefreshCw, Send, Trash2, Upload } from 'lucide-react'
import { useRef, useState, type DragEvent, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { aApiError, type ApiError } from '../../api/cliente'
import { predios, radicar, tiposModificacion } from '../../api/servicios'
import type { Predio, TipoModificacion } from '../../api/tipos'
import { useDatos } from '../../api/useDatos'
import { Alerta } from '../../components/Alerta'
import { Campo, MensajeError } from '../../components/Campo'
import { Cargando } from '../../components/Cargando'
import { formatearTamano } from '../../formato'
import {
  ACCEPT_ANEXOS,
  AREA_MAX,
  DESCRIPCION_MAX,
  DESCRIPCION_MIN,
  FORMULARIO_VACIO,
  MAX_ANEXOS,
  OPCION_MANUAL,
  clasificarErroresServidor,
  generarClaveIdempotencia,
  numeroPredialDe,
  validarFormulario,
  type ErroresFormulario,
  type FormularioSolicitud,
} from './formularioSolicitud'

const cargarCatalogos = () => Promise.all([predios(), tiposModificacion()])

export function NuevaSolicitud() {
  const { estado, recargar } = useDatos(cargarCatalogos)

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div>
        <Link to="/ciudadano/solicitudes" className="enlace inline-flex items-center gap-1 text-sm">
          <ArrowLeft aria-hidden="true" className="size-4" />
          Volver a mis solicitudes
        </Link>
        <h1 className="mt-3 text-2xl font-bold text-slate-900">Nueva solicitud de permiso</h1>
        <p className="mt-1 text-sm text-slate-600">
          Solicite permiso para modificar su predio. Los campos marcados con{' '}
          <span className="text-red-600">*</span> son obligatorios.
        </p>
      </div>

      {estado.tipo === 'cargando' && <Cargando texto="Cargando sus predios…" />}
      {estado.tipo === 'error' && (
        <Alerta
          tipo="error"
          titulo="No fue posible cargar el formulario"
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
      {estado.tipo === 'listo' && estado.datos[0].length === 0 && (
        <Alerta tipo="aviso" titulo="Su cuenta no tiene predios asociados">
          Para radicar una solicitud debe tener al menos un predio asociado a su cuenta. Comuníquese con la
          Alcaldía para actualizar la información catastral.
        </Alerta>
      )}
      {estado.tipo === 'listo' && estado.datos[0].length > 0 && (
        <FormularioNuevaSolicitud predios={estado.datos[0]} tipos={estado.datos[1]} />
      )}
    </div>
  )
}

function idCampoConError(errores: ErroresFormulario, formulario: FormularioSolicitud): string | null {
  const claves = Object.keys(errores)
  if (claves.includes('numeroPredial')) {
    return formulario.predioSeleccionado === OPCION_MANUAL ? 'predio-manual' : 'predio'
  }
  if (claves.includes('tipoModificacion')) return 'tipo'
  if (claves.includes('descripcion')) return 'descripcion'
  if (claves.includes('areaM2')) return 'area'
  if (claves.some((c) => c.startsWith('anexos'))) return 'anexos'
  if (claves.includes('autorizaTratamientoDatos')) return 'autoriza'
  return null
}

function tituloErrorServidor(error: ApiError): string {
  switch (error.status) {
    case 0:
      return 'No fue posible comunicarse con el servidor. Puede reintentar: el envío no se duplicará.'
    case 400:
      return 'La solicitud no fue radicada. Revise los datos marcados.'
    case 403:
      return 'Solo los ciudadanos pueden radicar solicitudes.'
    case 413:
      return 'Los archivos superan el tamaño máximo permitido (5 MB por archivo, 25 MB en total).'
    default:
      return 'La solicitud no fue radicada.'
  }
}

interface PropsFormulario {
  predios: Predio[]
  tipos: TipoModificacion[]
}

function FormularioNuevaSolicitud({ predios: listaPredios, tipos }: PropsFormulario) {
  const navigate = useNavigate()
  // Se genera una sola vez al montar y se reutiliza en los reintentos (idempotencia).
  const [claveIdempotencia] = useState(generarClaveIdempotencia)
  const [formulario, setFormulario] = useState<FormularioSolicitud>(FORMULARIO_VACIO)
  const [errores, setErrores] = useState<ErroresFormulario>({})
  const [resumenError, setResumenError] = useState<{ titulo: string; detalle: string[] } | null>(null)
  const [enviando, setEnviando] = useState(false)
  const [arrastrando, setArrastrando] = useState(false)
  const entradaArchivos = useRef<HTMLInputElement>(null)

  const actualizar = <K extends keyof FormularioSolicitud>(
    campo: K,
    valor: FormularioSolicitud[K],
    claveError: string,
  ) => {
    setFormulario((actual) => ({ ...actual, [campo]: valor }))
    setErrores((actual) => Object.fromEntries(Object.entries(actual).filter(([clave]) => clave !== claveError)))
  }

  const limpiarErroresAnexos = () =>
    setErrores((actual) =>
      Object.fromEntries(Object.entries(actual).filter(([clave]) => !clave.startsWith('anexos'))),
    )

  const agregarArchivos = (lista: FileList | null) => {
    if (!lista || lista.length === 0) return
    const nuevos = Array.from(lista)
    setFormulario((actual) => ({ ...actual, anexos: [...actual.anexos, ...nuevos] }))
    limpiarErroresAnexos()
    if (entradaArchivos.current) entradaArchivos.current.value = ''
  }

  const quitarArchivo = (indice: number) => {
    setFormulario((actual) => ({ ...actual, anexos: actual.anexos.filter((_, i) => i !== indice) }))
    limpiarErroresAnexos()
  }

  const soltarArchivos = (evento: DragEvent<HTMLDivElement>) => {
    evento.preventDefault()
    setArrastrando(false)
    agregarArchivos(evento.dataTransfer.files)
  }

  const enviar = async (evento: FormEvent<HTMLFormElement>) => {
    evento.preventDefault()
    if (enviando) return

    const encontrados = validarFormulario(formulario)
    setErrores(encontrados)
    if (Object.keys(encontrados).length > 0) {
      setResumenError({ titulo: 'Revise los campos marcados antes de enviar.', detalle: [] })
      const id = idCampoConError(encontrados, formulario)
      if (id) document.getElementById(id)?.focus()
      return
    }

    setResumenError(null)
    setEnviando(true)
    try {
      const respuesta = await radicar(
        {
          claveIdempotencia,
          numeroPredial: numeroPredialDe(formulario),
          tipoModificacion: formulario.tipoModificacion,
          descripcion: formulario.descripcion.trim(),
          areaM2: Number(formulario.area),
          autorizaTratamientoDatos: formulario.autoriza,
        },
        formulario.anexos,
      )
      navigate(`/ciudadano/solicitudes/${encodeURIComponent(respuesta.radicado)}`, {
        state: { radicadoNuevo: respuesta.radicado },
      })
    } catch (error) {
      const apiError = aApiError(error)
      const { porCampo, generales } = clasificarErroresServidor(apiError.errores)
      const hayErroresPorCampo = Object.keys(porCampo).length > 0
      setErrores(porCampo)
      setResumenError({
        titulo: tituloErrorServidor(apiError),
        detalle: generales.length > 0 ? generales : hayErroresPorCampo ? [] : [apiError.detail],
      })
      setEnviando(false)
      const id = idCampoConError(porCampo, formulario)
      if (id) document.getElementById(id)?.focus()
    }
  }

  const largoDescripcion = formulario.descripcion.trim().length
  const errorAnexosGeneral = errores.anexos

  return (
    <form onSubmit={enviar} noValidate className="tarjeta space-y-6 p-5 sm:p-8">
      <fieldset className="space-y-4">
        <legend className="text-base font-semibold text-slate-900">Ubicación del predio</legend>
        <Campo
          id="predio"
          etiqueta="Predio"
          requerido
          error={formulario.predioSeleccionado === OPCION_MANUAL ? undefined : errores.numeroPredial}
          ayuda="Si su predio no aparece en la lista, elija «Escribir el número predial»."
        >
          {(control) => (
            <select
              {...control}
              className="entrada"
              value={formulario.predioSeleccionado}
              onChange={(e) => actualizar('predioSeleccionado', e.target.value, 'numeroPredial')}
            >
              <option value="">Seleccione un predio</option>
              {listaPredios.map((predio) => (
                <option key={predio.numeroPredial} value={predio.numeroPredial}>
                  {predio.numeroPredial} — {predio.direccion}
                </option>
              ))}
              <option value={OPCION_MANUAL}>Escribir el número predial</option>
            </select>
          )}
        </Campo>
        {formulario.predioSeleccionado === OPCION_MANUAL && (
          <Campo id="predio-manual" etiqueta="Número predial" requerido error={errores.numeroPredial}>
            {(control) => (
              <input
                {...control}
                type="text"
                className="entrada font-mono"
                placeholder="MOSQ-DEMO-0001"
                autoComplete="off"
                value={formulario.predioManual}
                onChange={(e) => actualizar('predioManual', e.target.value, 'numeroPredial')}
              />
            )}
          </Campo>
        )}
      </fieldset>

      <hr className="border-slate-200" />
      <fieldset className="space-y-4">
        <legend className="text-base font-semibold text-slate-900">Datos de la obra</legend>
        <Campo id="tipo" etiqueta="Tipo de modificación" requerido error={errores.tipoModificacion}>
          {(control) => (
            <select
              {...control}
              className="entrada"
              value={formulario.tipoModificacion}
              onChange={(e) => actualizar('tipoModificacion', e.target.value, 'tipoModificacion')}
            >
              <option value="">Seleccione el tipo de modificación</option>
              {tipos.map((tipo) => (
                <option key={tipo.codigo} value={tipo.codigo}>
                  {tipo.nombre}
                </option>
              ))}
            </select>
          )}
        </Campo>
        <Campo
          id="descripcion"
          etiqueta="Descripción de la obra"
          requerido
          error={errores.descripcion}
          ayuda={
            <span className="flex justify-between gap-2">
              <span>
                Entre {DESCRIPCION_MIN} y {DESCRIPCION_MAX} caracteres.
              </span>
              <span
                className={
                  largoDescripcion > 0 && largoDescripcion < DESCRIPCION_MIN ? 'font-medium text-amber-700' : ''
                }
              >
                {largoDescripcion}/{DESCRIPCION_MAX}
              </span>
            </span>
          }
        >
          {(control) => (
            <textarea
              {...control}
              rows={5}
              maxLength={DESCRIPCION_MAX}
              className="entrada resize-y"
              placeholder="Describa la obra que desea realizar (datos ficticios)."
              value={formulario.descripcion}
              onChange={(e) => actualizar('descripcion', e.target.value, 'descripcion')}
            />
          )}
        </Campo>
        <Campo
          id="area"
          etiqueta="Área a intervenir (m²)"
          requerido
          error={errores.areaM2}
          ayuda="Mayor que 0 y máximo 10.000 m², con hasta dos decimales."
          className="sm:max-w-xs"
        >
          {(control) => (
            <input
              {...control}
              type="number"
              inputMode="decimal"
              step="0.01"
              min="0.01"
              max={AREA_MAX}
              className="entrada"
              value={formulario.area}
              onChange={(e) => actualizar('area', e.target.value, 'areaM2')}
            />
          )}
        </Campo>
      </fieldset>

      <hr className="border-slate-200" />
      <fieldset className="space-y-3">
        <legend className="text-base font-semibold text-slate-900">Soportes</legend>
        <div
          onDragOver={(e) => {
            e.preventDefault()
            setArrastrando(true)
          }}
          onDragLeave={() => setArrastrando(false)}
          onDrop={soltarArchivos}
          className={`rounded-xl border-2 border-dashed p-5 text-center transition-colors ${
            arrastrando
              ? 'border-primario-500 bg-primario-50'
              : errorAnexosGeneral
                ? 'border-red-300 bg-red-50/40'
                : 'border-slate-300 bg-slate-50'
          }`}
        >
          <Upload aria-hidden="true" className="mx-auto size-8 text-slate-400" />
          <label htmlFor="anexos" className="mt-2 block text-sm font-medium text-slate-800">
            Anexos (soportes de la solicitud)<span aria-hidden="true" className="ml-0.5 text-red-600">*</span>
          </label>
          <p id="anexos-ayuda" className="mt-1 text-xs text-slate-500">
            De 1 a {MAX_ANEXOS} archivos PDF, JPG o PNG de máximo 5 MB cada uno. Use solo documentos de
            demostración.
          </p>
          <input
            ref={entradaArchivos}
            id="anexos"
            type="file"
            multiple
            accept={ACCEPT_ANEXOS}
            className="peer sr-only"
            aria-describedby={errorAnexosGeneral ? 'anexos-ayuda anexos-error' : 'anexos-ayuda'}
            aria-invalid={errorAnexosGeneral ? true : undefined}
            onChange={(e) => agregarArchivos(e.target.files)}
          />
          <label
            htmlFor="anexos"
            aria-hidden="true"
            className="boton boton-secundario mt-3 cursor-pointer peer-focus-visible:ring-4 peer-focus-visible:ring-primario-300"
          >
            <Paperclip className="size-4" />
            Seleccionar archivos
          </label>
          <p className="mt-2 text-xs text-slate-500">o arrástrelos a este recuadro.</p>
        </div>
        {errorAnexosGeneral && <MensajeError id="anexos-error">{errorAnexosGeneral}</MensajeError>}

        {formulario.anexos.length > 0 && (
          <ul aria-label="Archivos seleccionados" className="divide-y divide-slate-200 rounded-lg border border-slate-200">
            {formulario.anexos.map((archivo, indice) => {
              const errorArchivo = errores[`anexos[${indice}]`]
              return (
                <li
                  key={`${archivo.name}-${archivo.size}-${archivo.lastModified}-${indice}`}
                  className={`p-3 ${errorArchivo ? 'bg-red-50/60' : ''}`}
                >
                  <div className="flex items-center gap-3">
                    <FileText aria-hidden="true" className="size-5 shrink-0 text-slate-500" />
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-medium text-slate-900" title={archivo.name}>
                        {archivo.name}
                      </p>
                      <p className="text-xs text-slate-500">{formatearTamano(archivo.size)}</p>
                    </div>
                    <button
                      type="button"
                      onClick={() => quitarArchivo(indice)}
                      aria-label={`Quitar ${archivo.name}`}
                      className="boton boton-secundario px-3 py-1.5"
                    >
                      <Trash2 aria-hidden="true" className="size-4" />
                      Quitar
                    </button>
                  </div>
                  {errorArchivo && <MensajeError>{errorArchivo}</MensajeError>}
                </li>
              )
            })}
          </ul>
        )}
      </fieldset>

      <div className="border-t border-slate-200 pt-6">
        <div className="flex items-start gap-3">
          <input
            id="autoriza"
            type="checkbox"
            className="mt-0.5 size-5 shrink-0 accent-primario-700"
            checked={formulario.autoriza}
            aria-invalid={errores.autorizaTratamientoDatos ? true : undefined}
            aria-describedby={errores.autorizaTratamientoDatos ? 'autoriza-error' : undefined}
            onChange={(e) => actualizar('autoriza', e.target.checked, 'autorizaTratamientoDatos')}
          />
          <label htmlFor="autoriza" className="text-sm text-slate-800">
            Autorizo el tratamiento de mis datos personales conforme a la Ley 1581 de 2012 (texto de
            demostración)
            <span aria-hidden="true" className="ml-0.5 text-red-600">
              *
            </span>
          </label>
        </div>
        {errores.autorizaTratamientoDatos && (
          <MensajeError id="autoriza-error">{errores.autorizaTratamientoDatos}</MensajeError>
        )}
      </div>

      {resumenError && (
        <Alerta tipo="error" titulo={resumenError.titulo}>
          {resumenError.detalle.length > 0 && (
            <ul className="list-inside list-disc space-y-0.5">
              {resumenError.detalle.map((mensaje) => (
                <li key={mensaje}>{mensaje}</li>
              ))}
            </ul>
          )}
        </Alerta>
      )}

      <div className="flex flex-col-reverse gap-3 border-t border-slate-200 pt-6 sm:flex-row sm:justify-end">
        <Link to="/ciudadano/solicitudes" className="boton boton-secundario">
          Cancelar
        </Link>
        <button type="submit" disabled={enviando} className="boton boton-primario">
          {enviando ? (
            <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
          ) : (
            <Send aria-hidden="true" className="size-4" />
          )}
          {enviando ? 'Enviando…' : 'Radicar solicitud'}
        </button>
      </div>
    </form>
  )
}
