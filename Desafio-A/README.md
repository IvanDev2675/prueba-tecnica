# Desafío A — Migración de reglas de negocio de Oracle PL/SQL a PostgreSQL

Plan de ejecución para migrar un sistema grande cuyas reglas de negocio viven en Oracle PL/SQL hacia
Java 17 y PostgreSQL, usando agentes de IA para **entender y documentar** el código. La IA acelera
el análisis; la **corrección del resultado la garantizan** las pruebas de equivalencia contra Oracle
y la revisión humana.

**Empiece por el plan:** [PLAN_DESAFIO_A.md](PLAN_DESAFIO_A.md).

## El reto

Un sistema de información de gran tamaño tiene Angular en el frontend, Java 17 como capa de
orquestación y las reglas de negocio concentradas en paquetes PL/SQL de Oracle. Se busca reducir la
dependencia de Oracle y evaluar PostgreSQL como destino. Se pide un plan que cubra:

1. **Diagnóstico y alcance**: inventario de paquetes, procedimientos, funciones, disparadores,
   procesos programados y dependencias; reglas críticas, uso real y comportamientos sin pruebas.
2. **Estrategia de migración**: qué lógica queda en la base de datos y cuál pasa a Java; un piloto
   con su representatividad, rendimiento y riesgo.
3. **Uso de IA**: herramientas para entender el código, documentar reglas, proponer conversiones y
   generar pruebas, con un ejemplo de verificación de una sugerencia de la IA.
4. **Control de costos de IA**: supuestos de volumen, modelos, tokens y tarifas; medición, alertas,
   topes y respuesta ante sobreconsumo; costo de construir separado del costo de operar.

Además: qué se entrega primero, cómo se organiza el equipo y qué evidencias se exigen antes de
producción. **Este reto es un plan; no pide prototipo.**

## Lo que pide el reto y dónde está

| Pedido | Dónde |
|---|---|
| Bloque 1: qué se entrega primero, equipo y evidencias para producción | [PLAN · secciones 0, 1, 2 y 9](PLAN_DESAFIO_A.md) |
| 1. Diagnóstico y alcance: inventario, reglas críticas, uso real y huecos de pruebas | [PLAN · sección 3](PLAN_DESAFIO_A.md) |
| 2. Estrategia: base de datos o Java, piloto, equivalencia y transición reversible | [PLAN · sección 4](PLAN_DESAFIO_A.md) |
| 3. Uso de IA: agentes, historias técnicas y ejemplo de verificación | [PLAN · sección 5](PLAN_DESAFIO_A.md) |
| Herramientas, ambientes y datos que van o no a la IA | [PLAN · sección 6](PLAN_DESAFIO_A.md) |
| 4. Control de costos de IA | [PLAN · sección 7](PLAN_DESAFIO_A.md) |
| Calidad: criterios medibles, pruebas automatizadas y revisión humana | [PLAN · sección 8](PLAN_DESAFIO_A.md) |
| Documentación y dónde queda | [PLAN · sección 10](PLAN_DESAFIO_A.md) |
| Riesgos e incertidumbres | [PLAN · sección 11](PLAN_DESAFIO_A.md) |

## Decisiones clave

| Tema | Decisión |
|---|---|
| Primer entregable | Inventario verificable obtenido **sin IA**: snapshot del PL/SQL en Git, grafo Java → PL/SQL → tablas y mapa de uso real (`V$SQL`) |
| Ubicación de la lógica | Reglas y cálculos a Java (se pueden probar y versionar); integridad y operaciones masivas en PostgreSQL |
| Principio | Migrar tal cual y corregir después, en historias aparte |
| Piloto | Liquidación de mora de cartera: representatividad ≥ 70 %, rendimiento ≤ 1,2× Oracle y 0 diferencias |
| IA | Orquestador LangGraph con cuatro agentes; LiteLLM (topes) y Langfuse (trazas y costo); Claude en Microsoft Foundry |
| Verificación | Pruebas de caracterización y equivalencia contra Oracle; ejecución en paralelo antes del corte |
| Transición | Feature flag por proceso (`ORACLE`, `SHADOW`, `POSTGRES`) y reversión ensayada |
| Costo de construir con IA | ≈ USD 685 con topes duros de USD 920; operar cuesta USD 0 en IA |

## Diagramas

| Diagrama | Fuente |
|---|---|
| [Arquitectura](diagramas/arquitectura.png) | [arquitectura.mmd](diagramas/arquitectura.mmd) |
| [Secuencia del análisis de un proceso](diagramas/secuencia.png) | [secuencia.mmd](diagramas/secuencia.mmd) |
| [Despliegue en Azure](diagramas/despliegue.png) | [despliegue.mmd](diagramas/despliegue.mmd) |

```text
Desafio-A/
  README.md            esta página
  PLAN_DESAFIO_A.md    plan de ejecución completo
  diagramas/           fuentes Mermaid (.mmd) e imágenes
```
