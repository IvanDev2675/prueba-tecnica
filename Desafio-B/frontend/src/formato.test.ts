import { describe, expect, it } from 'vitest'
import { etiquetaAccion, etiquetaEstado, formatearDinero, formatearFecha, formatearTamano } from './formato'

/** Intl usa espacios no separables; se normalizan para comparar. */
const normalizar = (texto: string) => texto.replace(/[\u00a0\u202f]/g, ' ')

describe('formato', () => {
  it('muestra la fecha en hora de Bogotá (UTC-5)', () => {
    // 20:04 UTC = 3:04 p. m. en Colombia
    expect(normalizar(formatearFecha('2026-12-08T20:04:05.123Z'))).toMatch(/^8\D.*2026.*3:04 p\. m\./)
  })

  it('usa el día de Bogotá cuando en UTC ya es el día siguiente', () => {
    // 02:30 UTC del 9 de diciembre = 9:30 p. m. del 8 de diciembre en Colombia
    const texto = normalizar(formatearFecha('2026-12-09T02:30:00Z'))
    expect(texto).toMatch(/^8\D/)
    expect(texto).toMatch(/9:30 p\. m\./)
  })

  it('muestra un guion si no hay fecha', () => {
    expect(formatearFecha(null)).toBe('—')
  })

  it('formatea el dinero en pesos colombianos', () => {
    expect(normalizar(formatearDinero(125000))).toBe('$ 125.000')
  })

  it('formatea el tamaño de los archivos', () => {
    expect(formatearTamano(20480)).toBe('20 KB')
    expect(normalizar(formatearTamano(5 * 1024 * 1024))).toBe('5 MB')
  })

  it('traduce los enumerados al español', () => {
    expect(etiquetaEstado.EN_REVISION).toBe('En revisión')
    expect(etiquetaAccion.PAGO_CONFIRMADO).toBe('Pago confirmado')
  })
})
