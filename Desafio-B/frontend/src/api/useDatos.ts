import { useCallback, useEffect, useState } from 'react'
import { aApiError, type ApiError } from './cliente'

export type EstadoCarga<T> =
  | { tipo: 'cargando' }
  | { tipo: 'error'; error: ApiError }
  | { tipo: 'listo'; datos: T }

interface Resultado<T> {
  cargar: () => Promise<T>
  intento: number
  estado: EstadoCarga<T>
}

/**
 * Carga datos de la API al montar, al llamar `recargar` y cada vez que cambia `cargar`
 * (que debe memorizarse con useCallback o declararse fuera del componente).
 */
export function useDatos<T>(cargar: () => Promise<T>) {
  const [intento, setIntento] = useState(0)
  const [resultado, setResultado] = useState<Resultado<T> | null>(null)

  useEffect(() => {
    let activo = true
    cargar().then(
      (datos) => {
        if (activo) setResultado({ cargar, intento, estado: { tipo: 'listo', datos } })
      },
      (error: unknown) => {
        if (activo) setResultado({ cargar, intento, estado: { tipo: 'error', error: aApiError(error) } })
      },
    )
    return () => {
      activo = false
    }
  }, [cargar, intento])

  // Mientras la respuesta no corresponda a la carga vigente, se muestra "cargando".
  const vigente = resultado !== null && resultado.cargar === cargar && resultado.intento === intento
  const estado: EstadoCarga<T> = vigente ? resultado.estado : { tipo: 'cargando' }

  const recargar = useCallback(() => setIntento((n) => n + 1), [])
  const reemplazar = useCallback(
    (datos: T) => setResultado({ cargar, intento, estado: { tipo: 'listo', datos } }),
    [cargar, intento],
  )

  return { estado, recargar, reemplazar }
}
