# Desafío A — Plan de ejecución: migración Oracle PL/SQL → PostgreSQL asistida por IA

**Prueba técnica Líder Técnico de IA · Sysman S.A.S.**

> **Idea central.** La IA reduce el tiempo de *entender y documentar* 80 paquetes PL/SQL, que es la parte más costosa de la migración.
> La *garantía de que el resultado es correcto* no depende de la IA: la dan las pruebas de equivalencia contra Oracle y la revisión humana.
> El desarrollo no espera al negocio; el paso a producción sí.

---

## 0. Resumen ejecutivo

| Pregunta del Bloque 1 | Respuesta corta | Sección |
|---|---|---|
| ¿Qué se entrega primero? | El **inventario verificable** del sistema: snapshot del código Oracle en Git, mapa de dependencias Java → PL/SQL → tablas y mapa de uso real. Sin esto no se puede estimar, priorizar ni dimensionar el costo de IA. | 1 |
| ¿Cómo se organiza el equipo? | Líder técnico de IA, 1 desarrollador senior, 1 desarrollador junior, 1 QA y la persona de negocio (cliente). El líder opera los agentes; los desarrolladores validan e implementan; QA certifica la equivalencia; el negocio valida reglas sin bloquear el desarrollo. | 2 |
| ¿Qué evidencias se exigen para producción? | Cero diferencias en pruebas de equivalencia y en N ciclos de ejecución en paralelo (incluido un cierre mensual), rendimiento p95 ≤ 1,2× Oracle, reversión ensayada y reglas críticas confirmadas por el negocio. | 9 |

**Supuestos del sistema** (se recalculan con el inventario real en la Fase 0):

| Supuesto | Valor |
|---|---|
| Paquetes PL/SQL | 80, promedio 1.500 líneas (≈ 120.000 líneas) |
| Clases Java que acceden a la base de datos | 200, promedio 300 líneas (≈ 60.000 líneas) |
| Procesos de negocio identificables | ≈ 16 (unos 5 paquetes por proceso) |
| Historias técnicas (HT) resultantes | ≈ 7 por proceso → ≈ 112 |

---

## 1. Qué se entrega primero: fases y entregables

```mermaid
flowchart LR
  F0[Fase 0<br/>Habilitación e inventario] --> F1[Fase 1<br/>Análisis con IA del piloto]
  F1 --> F2[Fase 2<br/>Construcción del piloto]
  F2 --> F3[Fase 3<br/>Ejecución paralela y decisión]
  F3 --> F4[Fase 4<br/>Siguientes procesos]
```

| Fase | Entregables | Criterio de salida |
|---|---|---|
| **0. Habilitación e inventario** | 1. Repositorio `legacy-snapshot` con todo el código PL/SQL, DDL y Java.<br/>2. Inventario y grafo de dependencias.<br/>3. Mapa de uso real.<br/>4. Reporte de evaluación de ora2pg.<br/>5. LiteLLM, Langfuse y el orquestador LangGraph operando en ambiente autorizado. | Inventario completo y conciliado contra `ALL_OBJECTS`; presupuesto de IA recalculado con el volumen real. |
| **1. Análisis del piloto** | Fichas de análisis Java y PL/SQL, `VALIDACIONES.md` y HT con su Spec Kit del proceso piloto. | El desarrollador senior y el líder técnico revisaron el 100 % de las fichas del piloto; precisión de reglas extraídas ≥ 90 %. |
| **2. Construcción del piloto** | Pruebas de caracterización, esquema en PostgreSQL, reglas en Java, servicio con feature flag. | Pruebas de equivalencia con 0 diferencias. |
| **3. Ejecución paralela y decisión** | Informe de ejecución en paralelo (shadow run) e informe de continuar o no. | Evidencias de la sección 9 cumplidas. |
| **4. Siguientes procesos** | Mismo ciclo, un proceso a la vez, en el orden propuesto por el análisis y la prioridad del negocio. | Igual que en la Fase 3, por proceso. |

**Por qué el inventario va primero:** es el insumo de todo lo demás (alcance, orden, presupuesto de IA y elección del piloto) y se obtiene con consultas deterministas, sin costo de IA y sin riesgo.

---

## 2. Organización del equipo

| Rol | Responsabilidad |
|---|---|
| **Líder técnico de IA** | Diseña y opera el proceso con agentes (orquestador, prompts, LiteLLM, Langfuse). Controla el presupuesto de IA. Aprueba las HT, los specs y la ubicación de la lógica (base de datos o Java). Revisa los pull requests del desarrollador senior. Decide el go/no-go técnico. |
| **Desarrollador senior** | Ejecuta la extracción y el inventario con su acceso a la base de datos. Revisa las fichas de la IA contra el código PL/SQL y Java. Implementa las HT complejas: reglas críticas, esquema en PostgreSQL con ora2pg, lógica que queda en la base, rendimiento. Revisa los pull requests del junior. |
| **Desarrollador junior** | Implementa las HT de menor riesgo guiado por el Spec Kit: reglas simples, adaptación de servicios Java, feature flags. Apoya la construcción de pruebas. |
| **QA** | Construye y ejecuta las pruebas de caracterización y equivalencia, compara los resultados de la ejecución paralela y arma el paquete de evidencias para el corte. |
| **Persona de negocio (cliente)** | Entrega el calendario de procesos (cierres, liquidaciones). Responde `VALIDACIONES.md`. Confirma las reglas críticas y aprueba el corte de cada proceso. |

**Accesos a la base de datos** (no hay DBA dedicado):
- Los desarrolladores usan un **usuario de solo lectura en Oracle** con permiso para consultar el diccionario de datos y las vistas `V$SQL` / `V$SQLAREA`.
- En **PostgreSQL de desarrollo y pruebas** tienen permisos de escritura para crear el esquema y cargar datos.
- Los cambios en ambientes productivos se hacen por el proceso de despliegue de Sysman, no manualmente.

**Forma de trabajo**
- Todo código generado con IA entra por *pull request* con revisión humana obligatoria. La IA no aprueba ni fusiona.
- Con un equipo de este tamaño, los procesos se migran **uno a la vez**, en el orden que propone el análisis.
- El desarrollador que toma una HT gestiona con el negocio sus validaciones pendientes.
- Demo quincenal con métricas: diferencias de equivalencia, costo de IA por HT y reglas pendientes.

---

## 3. Diagnóstico y alcance

### 3.1 Obtención del código y del inventario (sin IA)

Con el **usuario de solo lectura** en Oracle, el desarrollador senior ejecuta un script en Python (`python-oracledb`) que exporta cada objeto a un archivo y lo versiona en Git (`legacy-snapshot`). En muchos sistemas el PL/SQL no está versionado y la única fuente de verdad es la base de datos, así que esta foto ya es un entregable valioso.

| Qué se inventaría | Fuente |
|---|---|
| Paquetes, procedimientos, funciones, tipos | `ALL_OBJECTS`, `ALL_SOURCE`, `DBMS_METADATA.GET_DDL` |
| Disparadores | `ALL_TRIGGERS` |
| Procesos programados | `DBA_SCHEDULER_JOBS`, `DBA_JOBS` |
| Dependencias entre objetos | `ALL_DEPENDENCIES` |
| Vistas, vistas materializadas, secuencias, sinónimos, DB links | `ALL_VIEWS`, `ALL_MVIEWS`, `ALL_SEQUENCES`, `ALL_SYNONYMS`, `ALL_DB_LINKS` |
| Construcciones propias de Oracle | Búsqueda en el código: `CONNECT BY`, `DBMS_*`, `UTL_*`, `PRAGMA AUTONOMOUS_TRANSACTION`, `EXECUTE IMMEDIATE`, variables globales de paquete |
| Quién llama desde Java | Análisis estático (JavaParser): `{call PKG.PROC}`, `CallableStatement`, `@Procedure`, `nativeQuery = true`, XML de MyBatis |
| Esfuerzo estimado de conversión | Reporte de ora2pg (`SHOW_REPORT --estimate_cost`) |

**Resultado:** un grafo unificado `Pantalla/Endpoint → Servicio Java → PKG.PROC → Tablas`, más los puntos de entrada que no pasan por Java (procesos programados, disparadores, llamadas externas).

```
legacy-snapshot/
 ├── plsql/packages/PKG_MORA.pks, PKG_MORA.pkb
 ├── plsql/triggers/   plsql/jobs/   ddl/
 ├── java/                       (copia del repositorio Java)
 └── metadata/grafo.json, uso_real.json, ora2pg_report.html
```

### 3.2 Uso real: qué se ejecuta de verdad

No todo lo que existe en la base de datos se usa. Para saberlo se consultan dos vistas que Oracle trae por defecto:

- **`V$SQL`**: Oracle guarda en memoria cada sentencia SQL que se ha ejecutado recientemente, con cuántas veces se ejecutó y **desde qué paquete o procedimiento** (columna `PROGRAM_ID`).
- **`V$SQLAREA`**: la misma información, pero agrupada por sentencia. Sirve para ver el total de forma más compacta.

Consulta de ejemplo: cuántas veces se ejecutó SQL desde cada paquete.

```sql
SELECT o.object_name AS paquete, SUM(s.executions) AS ejecuciones
FROM   v$sql s
JOIN   all_objects o ON o.object_id = s.program_id
GROUP  BY o.object_name
ORDER  BY ejecuciones DESC;
```

Como esa información vive en memoria, Oracle la va borrando con el tiempo. Por eso un script la **copia cada hora a una tabla propia** durante un ciclo de negocio completo.

El ciclo debe cubrir los procesos mensuales y anuales (cierres, liquidaciones). Esos procesos se cruzan con el **calendario de procesos** que entrega el negocio. Lo que no aparece ni en el uso ni en el calendario queda como candidato a **no migrar** y se confirma con el negocio.

### 3.3 Reglas críticas
Se marca como crítico lo que:
- escribe en tablas de dinero o de estados legales (cartera, pagos, liquidación, intereses), o
- la IA identifica en la ficha como cálculo financiero o cambio de estado legal.

Todas las reglas críticas aparecen en `VALIDACIONES.md` y **bloquean el corte** hasta ser confirmadas.

### 3.4 Comportamientos sin pruebas
Se cruza el inventario con las pruebas existentes (pruebas Java de integración que invocan procedimientos y utPLSQL si existe) y se arma la matriz:

| Uso | Criticidad | Cobertura | Prioridad |
|---|---|---|---|
| Alto | Alta | Sin pruebas | **1 — pruebas de caracterización antes de tocar nada** |
| Alto | Baja | Sin pruebas | 2 |
| Bajo | — | — | Confirmar si se migra |

---

## 4. Estrategia de migración

### 4.1 Qué queda en la base de datos y qué pasa a Java

| Criterio | Queda en PostgreSQL | Pasa a Java |
|---|---|---|
| Integridad de datos (constraints, claves, auditoría por disparador) | ✔ | |
| Operaciones masivas sobre muchos registros donde mover datos a Java es costoso | ✔ (PL/pgSQL o SQL) | |
| Reglas de negocio y cálculos (tasas, liquidaciones, validaciones) | | ✔ testeable, versionable, independiente del motor |
| Lógica que orquesta varios pasos o llama a otros sistemas | | ✔ |
| Código sin uso confirmado | Ninguno: **no se migra** | |

La recomendación por procedimiento la propone el agente de IA aplicando esta matriz; la aprueba el líder técnico.

### 4.2 Principios
1. **Migrar tal cual, corregir después.** Si se detecta un posible error en una regla, se migra igual y se abre una HT de corrección aparte. Mezclar migración con corrección rompe la verificación por equivalencia.
2. **El PL/SQL no se elimina durante la migración.** Sigue en producción hasta el corte del proceso.
3. **Diferencias conocidas Oracle → PostgreSQL** que se revisan en cada spec:

| Oracle | PostgreSQL | Riesgo |
|---|---|---|
| `''` es `NULL` | `''` ≠ `NULL` | Validaciones y comparaciones cambian |
| `DATE` incluye hora | `date` no incluye hora | Cálculo de días de mora |
| `NUMBER` sin precisión | `numeric` / tipos fijos | Redondeo de dinero |
| `ROUND` redondea alejándose de cero | Java exige `RoundingMode` explícito | Diferencias de centavos |
| Orden implícito, collation | Orden distinto sin `ORDER BY` | Reportes y paginación |
| Transacciones autónomas, variables globales de paquete | No existen igual | Rediseño en Java |

### 4.3 Piloto: proceso "Liquidación de mora de cartera"

| Dimensión | Cómo se mide | Umbral |
|---|---|---|
| **Representatividad** | % de tipos de objeto y construcciones Oracle del inventario que cubre el piloto (paquetes, disparador, proceso programado, orquestación Java, SQL masivo) | ≥ 70 % |
| **Rendimiento** | Tiempo del lote y p95 de operaciones en línea (el tiempo por debajo del cual termina el 95 % de las operaciones), Oracle vs Java + PostgreSQL, con el mismo volumen | ≤ 1,2× Oracle |
| **Riesgo** | Diferencias en pruebas de equivalencia y en ejecución paralela | 0 diferencias |

**Por qué este proceso:** combina reglas de dinero, paquetes con dependencias, disparadores, un proceso programado y orquestación Java, así que si funciona aquí el método se valida para el resto. El riesgo queda acotado porque en la ejecución paralela **Oracle sigue siendo el sistema de registro**: PostgreSQL calcula en paralelo y solo se comparan los resultados.

### 4.4 Datos para la ejecución paralela
- Carga inicial del esquema y datos con **ora2pg**.
- Para procesos por lote (como el piloto): antes de cada ciclo se copia el estado de entrada a PostgreSQL y ambos motores procesan la misma entrada. Se comparan las tablas resultantes (conteos, sumas y comparación fila por fila).

### 4.5 Transición reversible
- **Feature flag por proceso** en el servicio Java: `ORACLE` | `SHADOW` (ambos, Oracle manda) | `POSTGRES`.
- Corte solo con las evidencias de la sección 9.
- Ventana de reversión de N ciclos después del corte: Oracle queda en solo lectura con los datos de entrada conservados; revertir es cambiar el flag y reejecutar el lote en Oracle.

---

## 5. Uso de IA

### 5.1 Diseño: flujo orquestado con agentes especializados

Un orquestador construido con **LangGraph** (sección 5.2) define el orden, el presupuesto y los puntos de revisión humana. Dentro de los pasos que requieren explorar código, se usan agentes con herramientas (leer archivo, buscar referencias, consultar el grafo). Toda llamada a modelos pasa por **LiteLLM** y queda trazada en **Langfuse**, con los prompts versionados en Langfuse.

**Herramienta para cada tarea que pide el enunciado:**

| Tarea | Herramienta | Quién valida |
|---|---|---|
| Entender el código | Agentes Analista Java y Analista PL/SQL; JavaParser y diccionario de Oracle para el grafo | Desarrollador senior |
| Documentar reglas | Agente Consolidador y Agente Generador: fichas, `VALIDACIONES.md`, Spec Kit | Negocio y líder técnico |
| Proponer conversiones | ora2pg para tablas y DDL; Claude Code / Copilot para PL/SQL → Java o PL/pgSQL, guiados por el spec | Pruebas de equivalencia y pull request |
| Generar pruebas | El Agente PL/SQL propone casos límite; Claude Code / Copilot genera las pruebas JUnit; QA las completa con datos históricos | QA |

**Arquitectura** (fuente editable: [diagramas/arquitectura.mmd](diagramas/arquitectura.mmd))

![Arquitectura](diagramas/arquitectura.png)

Se lee de izquierda a derecha: el código sale de Oracle y del repositorio Java, el extractor lo guarda en Git, los cuatro agentes lo analizan en orden y entregan documentos al equipo, que implementa en Java + PostgreSQL. Todo ocurre dentro del ambiente de Sysman; lo único que sale es la llamada al modelo en Microsoft Foundry, que pasa por LiteLLM (controla el gasto) y queda registrada en Langfuse. Dónde corre cada pieza se ve en el diagrama de despliegue (sección 6.1).

**Secuencia del análisis de un proceso** (fuente editable: [diagramas/secuencia.mmd](diagramas/secuencia.mmd))

![Secuencia](diagramas/secuencia.png)

**Cómo leerla:** cada columna es un participante. Se lee de arriba hacia abajo siguiendo los números. La flecha continua es un pedido; la punteada es la respuesta. El recuadro *loop* indica que esos pasos se repiten.

| Paso | Qué pasa |
|---|---|
| 1-2 | El orquestador le entrega al Agente Java el servicio que inicia el proceso (por ejemplo, `CarteraService.liquidar()`). El agente devuelve una ficha: qué hace el servicio y qué paquetes de Oracle llama. |
| 3-4 | Por cada paquete que usa el proceso, el Agente PL/SQL lo analiza con el contexto de la ficha Java y devuelve su ficha: reglas de negocio, líneas donde están, dudas. Se empieza por los paquetes que no llaman a otros, para que los siguientes ya tengan el resumen de sus dependencias. |
| 5-6 | El Agente Consolidador junta todas las fichas y arma el proceso completo, de la pantalla a las tablas, con el orden en que deben hacerse las HT. |
| 7-8 | El Agente Generador produce las HT, su Spec Kit y el `VALIDACIONES.md` con las preguntas para el negocio. |
| 9-10 | El líder técnico y el desarrollador senior revisan. Solo lo aprobado pasa al tablero del equipo. |

Si alguna respuesta de un agente llega incompleta o con baja confianza, el orquestador la repite con un modelo de nivel superior (sección 7.1).

**Recorrido completo hasta producción**

```mermaid
%%{init: {"flowchart": {"curve": "linear"}}}%%
flowchart TB
  X[Extracción e inventario] --> AJ[Agente Analista Java]
  AJ --> AP[Agente Analista PL/SQL]
  AP --> C[Agente Consolidador]
  C --> S[HT + Spec Kit + VALIDACIONES.md]
  S --> R[Revisión humana]
  R --> D[Desarrollador implementa con su agente]
  D --> T[Pruebas de equivalencia]
  T --> P[Ejecución paralela y corte]
```

**Cómo se maneja el volumen (≈ 1,2 M tokens de PL/SQL):** ningún paso ve el sistema completo.
- El analista PL/SQL procesa **un paquete por llamada** (o un procedimiento si el paquete es muy grande). De los paquetes que invoca recibe solo sus fichas ya generadas, no su código; por eso se procesan primero las hojas del grafo.
- El consolidador trabaja con fichas, no con código.
- Java se analiza primero porque aporta los procesos de negocio y el propósito de cada llamada; los puntos de entrada que no pasan por Java (procesos programados, disparadores) se agregan desde el inventario.

**Salida estructurada:** cada ficha es JSON con esquema validado. Cada regla cita su origen (`PKG_MORA.CALCULAR`, líneas 120-145) para que el desarrollador la verifique en segundos, y lo que el modelo no puede deducir queda marcado como duda.

### 5.2 Tecnología de los agentes

**Decisión: LangGraph para orquestar, LangChain solo como conector de modelos, Pydantic para validar salidas.**

| Pieza | Para qué se usa |
|---|---|
| **LangGraph** (Python) | Define el flujo como un grafo: un nodo por agente, el ciclo por paquete y la regla de escalar al modelo siguiente si la respuesta falla. Guarda el estado en cada paso (*checkpoint*): si el análisis se cae en el paquete 47, se retoma desde ahí. Tiene pausas para revisión humana (*interrupt*). |
| **LangChain** | Solo para conectarse a LiteLLM y pedir salida estructurada. No se usan sus cadenas ni sus agentes prearmados. |
| **Pydantic** | Esquemas de las fichas. Si el JSON no cumple, el nodo falla y LangGraph aplica la regla de escalamiento. |
| **Herramientas de los agentes** | Funciones Python de **solo lectura** sobre `legacy-snapshot`: leer archivo, buscar referencias, consultar el grafo, leer ficha. Ningún agente escribe código ni se conecta a Oracle. |
| **Integración con Langfuse** | Callback nativo de Langfuse para LangChain/LangGraph: cada nodo queda como una traza con su costo. |

**Por qué LangGraph y no otras opciones:**

| Opción | Por qué no como base |
|---|---|
| Python sin framework | Habría que construir a mano el estado, los reintentos, la reanudación y las pausas para revisión. |
| Solo LangChain | Sus agentes deciden el flujo por su cuenta. Aquí el flujo debe ser fijo y auditable. |
| Claude Agent SDK | Muy bueno para un agente autónomo, pero menos control para un flujo de varios pasos con niveles de modelo distintos. Se usa indirectamente: Claude Code, en el puesto del desarrollador. |
| Microsoft Agent Framework | Opción válida y nativa de Azure. Se prefiere LangGraph por la integración directa con Langfuse y LiteLLM, que ya son la base del control de costos. |

**¿Se usan *Agent Cards*?** No en el sentido del protocolo A2A. Una *Agent Card* de A2A es un archivo JSON con el que un agente publica qué sabe hacer y en qué dirección atiende, para que **otros agentes de otros sistemas** lo descubran y lo llamen. Aquí los cuatro agentes son nodos de un mismo programa que el orquestador llama directamente; nadie necesita descubrirlos. Exponerlos con A2A sería complejidad sin beneficio.

Lo que sí se hace es documentar cada agente con una **ficha de agente** en `docs/AGENTES.md`, que cumple el mismo propósito de gobierno:

| Agente | Entrada | Salida | Herramientas | Modelo | Prompt en Langfuse | Límites |
|---|---|---|---|---|---|---|
| Analista Java | Punto de entrada del proceso | Ficha Java (JSON) | Leer archivo, buscar referencias, consultar grafo | Económico; estándar si hay lógica | `analista-java` | 15 llamadas a herramientas, 100.000 tokens por petición |
| Analista PL/SQL | Paquete + ficha Java + fichas de dependencias + DDL | Ficha PL/SQL (JSON) | Leer archivo, leer ficha, consultar grafo | Según metadatos (sección 7.1) | `analista-paquete-plsql` | 15 llamadas a herramientas, 1 escalamiento |
| Consolidador | Fichas del proceso | Proceso completo + orden de HT | Leer ficha, consultar grafo | Alto | `consolidador-proceso` | 10 llamadas a herramientas |
| Generador | Proceso consolidado | HT, Spec Kit, `VALIDACIONES.md` | Ninguna | Estándar | `generador-ht-spec` | Una llamada por HT |

Si más adelante otros equipos de Sysman necesitan consultar estos agentes desde sus propias herramientas, se podría exponerlos por A2A o publicar sus herramientas por MCP. Queda en mejoras futuras.

**Prompt principal en Langfuse** (`analista-paquete-plsql`, versionado):
```
Eres un analista senior de PL/SQL. Analiza SOLO el paquete entregado.
No inventes comportamiento: lo que no se pueda deducir del código va en "dudas".
Contexto: paquete {{nombre}}, propósito según Java {{contexto_java}},
DDL de tablas {{ddl}}, fichas de dependencias {{fichas}}, matriz de ubicación {{matriz}}.
1. Extrae cada regla de negocio con procedimiento y líneas exactas.
2. Lista construcciones propias de Oracle.
3. Recomienda ubicación por procedimiento (BD | JAVA | NO_MIGRAR) según la matriz.
4. Clasifica criticidad (dinero/estado legal) y complejidad.
5. Propón casos de caracterización con valores límite.
Responde solo JSON válido según {{json_schema}}.
```

### 5.3 Validación con el negocio: `VALIDACIONES.md`

El consolidador genera un archivo por proceso. El negocio valida **ejemplos**, no código. El desarrollador que toma la HT gestiona las respuestas y las registra en el mismo archivo. No bloquea el desarrollo; las reglas críticas sí bloquean el corte.

```markdown
# Validaciones — Proceso: Liquidación de mora

| ID | Regla (según el código actual) | Origen | Ejemplos (saldo $1.000.000) | Pregunta al negocio | HT | Estado | Respuesta |
|---|---|---|---|---|---|---|---|
| R-MORA-001 | Mora > 90 días → 2,5 % mensual; si no, 1,5 % | PKG_MORA.CALCULAR L120-145 | 89 d → $15.000 · 90 d → $15.000 · 91 d → $25.000 | ¿Siguen vigentes las tasas? ¿Con 90 días exactos aplica 1,5 %? | HT-104 | Pendiente | |
| R-MORA-002 | Saldo 0 no genera interés | PKG_MORA.CALCULAR L98 | saldo 0 → $0 | ¿Correcto? | HT-104 | Pendiente | |
```

### 5.4 Historias técnicas

**Orden por proceso** (lo propone el consolidador a partir del grafo; lo ajusta el líder técnico):

| # | HT | Depende de |
|---|---|---|
| 1 | Pruebas de caracterización contra Oracle (se graban entradas y salidas actuales) | — |
| 2 | Esquema y datos del proceso en PostgreSQL | — |
| 3 | Lógica que queda en la base: PL/SQL → PL/pgSQL | 2 |
| 4 | Reglas a Java, primero las hojas (`TasaVigente` antes que `CalculadoraMora`) | 1 |
| 5 | Servicio Java orquestador con feature flag | 3, 4 |
| 6 | Pruebas de equivalencia y ejecución paralela | 5 |
| 7 | Corte y retiro del PL/SQL del proceso | 6 + reglas críticas confirmadas |

Cada HT vive en Jira / Azure DevOps y enlaza su Spec Kit en el repositorio (`specs/<proceso>/<HT>/spec.md`, `plan.md`, `tasks.md`).

**Plantilla de HT con ejemplo:**

> **HT-104 — Migrar la regla de cálculo de mora de `PKG_MORA.CALCULAR` a Java**
>
> **Descripción.** Como equipo de migración, necesitamos que el cálculo de interés de mora se ejecute en Java con el mismo resultado que hoy produce `PKG_MORA.CALCULAR`, para retirar esta lógica de Oracle sin cambiar el comportamiento.
>
> **Contexto.** Proceso: Liquidación de mora. Invocado por `CarteraService.liquidar()` dentro de su transacción. Reglas: R-MORA-001, R-MORA-002. Origen: `PKG_MORA.pkb` L98-145. Spec: `specs/liquidar-mora/HT-104/`.
>
> **Dependencias.** HT-101 (caracterización), HT-103 (`TasaVigente`).
>
> **Definition of Ready (DoR)**
> - [ ] Spec Kit generado y revisado por el líder técnico.
> - [ ] Casos de caracterización de HT-101 disponibles (`casos_mora.csv`).
> - [ ] Reglas y dudas registradas en `VALIDACIONES.md`.
> - [ ] Dependencias terminadas o con interfaz acordada.
>
> **Criterios de aceptación**
> 1. Dados los casos de `casos_mora.csv`, cuando se ejecuta `CalculadoraMora`, entonces el 100 % de los resultados coincide **exactamente** con Oracle.
> 2. Dado un saldo de $1.000.000 con 91 días de mora, el interés es $25.000; con 90 días, $15.000.
> 3. Dado saldo 0, el interés es $0. Dados días de mora nulos, se reproduce el mismo comportamiento de Oracle (documentado en el spec).
> 4. Montos en `BigDecimal` con redondeo explícito equivalente a `ROUND` de Oracle.
> 5. Sin dependencias a clases de acceso a datos (lógica de dominio pura).
>
> **Definition of Done (DoD)**
> - [ ] Criterios de aceptación cubiertos por pruebas automatizadas en verde en CI.
> - [ ] Pull request revisado y aprobado por al menos un desarrollador distinto del autor.
> - [ ] Spec actualizado si hubo hallazgos; dudas nuevas registradas en `VALIDACIONES.md`.
> - [ ] Costo de IA de la HT visible en Langfuse (etiqueta `HT-104`).
> - [ ] Sin cambios de comportamiento: cualquier corrección va en una HT aparte.

### 5.5 Ejemplo: verificación de una sugerencia de IA

Regla ficticia en Oracle:
```sql
FUNCTION calcular_interes(p_saldo NUMBER, p_dias_mora NUMBER) RETURN NUMBER IS
BEGIN
  IF p_saldo = 0 THEN RETURN 0; END IF;
  IF p_dias_mora > 90 THEN RETURN ROUND(p_saldo * 0.025, 2);
  ELSE RETURN ROUND(p_saldo * 0.015, 2); END IF;
END;
```

La IA propone:
```java
public BigDecimal calcularInteres(BigDecimal saldo, int diasMora) {
    BigDecimal tasa = diasMora >= 90 ? new BigDecimal("0.025") : new BigDecimal("0.015");
    return saldo.multiply(tasa).setScale(2, RoundingMode.HALF_UP);
}
```

Verificación:
1. **Casos de caracterización** grabados desde Oracle (HT-101): valores límite (89, 90, 91 días; saldo 0; saldos con decimales; valores nulos) generados a partir de la ficha, más una muestra de entradas históricas ejecutada **dentro del ambiente autorizado** (los datos reales nunca se envían a la IA).
2. **Prueba parametrizada** (JUnit 5) que ejecuta los mismos casos contra el Java propuesto y compara con lo grabado de Oracle, con igualdad exacta.
3. **Resultado:** el caso de 90 días falla (Oracle devuelve $15.000 y la propuesta $25.000, porque la IA usó `>=` en vez de `>`). La sugerencia **se rechaza**, se corrige y se vuelve a ejecutar.
4. Solo se incorpora con el 100 % de coincidencia y la aprobación del pull request por un desarrollador.

Este ejemplo muestra por qué las pruebas, y no la confianza en el modelo, deciden qué entra al código.

---

## 6. Herramientas y ambientes

| Herramienta | Función | Criterio de selección |
|---|---|---|
| **python-oracledb** + consultas al diccionario | Extracción e inventario | Determinista, gratuito, usuario de solo lectura |
| **LangGraph + LangChain + Pydantic** | Orquestador de agentes y validación de fichas (sección 5.2) | Flujo fijo y auditable, reanudable, con pausas para revisión humana e integración nativa con Langfuse |
| **JavaParser** | Grafo de llamadas Java → Oracle | Exacto para patrones fijos de llamada |
| **ora2pg** | Conversión de DDL, carga de datos, estimación de esfuerzo | Estándar de facto para Oracle → PostgreSQL, código abierto |
| **Modelos en tres niveles** (Claude Haiku 5.5 / Sonnet 5.5 / Opus 5.5 en Microsoft Foundry, vía LiteLLM) | Agentes de análisis, consolidación y specs, según la sección 7.1 | Gastar razonamiento solo donde un error es caro |
| **LiteLLM** (self-hosted) | Pasarela única a modelos: claves por proyecto, presupuestos, enrutamiento | Control de costos y cambio de proveedor sin tocar código |
| **Langfuse** (self-hosted) | Trazas, costo por proyecto/HT, prompts versionados | Medición real del gasto y de la calidad de cada versión de prompt |
| **GitHub Spec Kit** | Formato `spec.md` / `plan.md` / `tasks.md` | Especificación revisable antes de generar código |
| **Claude Code / GitHub Copilot** | Agente del desarrollador para implementar HT | Integrado al flujo de trabajo del desarrollador |
| **JUnit 5 + Testcontainers** (Oracle Free y PostgreSQL) | Pruebas de caracterización y equivalencia | Reproducibles en CI con ambos motores |
| **Jira / Azure DevOps** | HT, DoR/DoD, tablero | Herramienta corporativa existente |

### Qué se envía a la IA y qué no

| Se puede enviar | Nunca se envía |
|---|---|
| Código PL/SQL y Java **limpiado** (sin credenciales, cadenas de conexión ni datos incrustados) | Filas de datos reales de clientes o contribuyentes |
| DDL y metadatos del inventario | Valores de parámetros capturados en `V$SQL` (pueden contener datos personales) |
| Datos ficticios y casos sintéticos | Credenciales, llaves, configuraciones de producción |

- LiteLLM y Langfuse corren en una máquina virtual dentro de la red privada de Sysman en Azure (sección 6.1).
- Los modelos se consumen en **Microsoft Foundry**, con despliegues *Hosted on Azure* y acceso por Private Link: el tráfico no pasa por internet y el procesamiento ocurre en infraestructura de Azure.
- Las pruebas con datos históricos reales se ejecutan solo en ambientes autorizados.

### 6.1 Despliegue en Azure

El diagrama de arquitectura de la sección 5.1 muestra **qué componentes hay y cómo se relacionan**. Este diagrama de despliegue muestra **dónde corre cada uno**. Fuente editable: [diagramas/despliegue.mmd](diagramas/despliegue.mmd).

![Despliegue](diagramas/despliegue.png)

**Supuesto:** Oracle está en el centro de datos de Sysman y el equipo trabaja con Azure DevOps.

#### Por qué Microsoft Foundry y no Azure OpenAI

| | Azure OpenAI | Microsoft Foundry |
|---|---|---|
| Qué es | El servicio de Azure para modelos de OpenAI (GPT) | La plataforma de Azure que reúne el catálogo de modelos: los de OpenAI, Claude y otros, bajo un mismo recurso |
| ¿Ofrece Claude? | No | Sí: Haiku 5.5, Sonnet 5.5 y Opus 5.5 disponibles *Hosted on Azure* |

**Decisión: Microsoft Foundry con despliegues de Claude *Hosted on Azure*.**
- El plan usa Claude para analizar código; Azure OpenAI no lo ofrece.
- La facturación llega en la misma cuenta de Azure de Sysman (Azure Marketplace), con las mismas tarifas por token de la sección 7.1.
- Autenticación con Microsoft Entra ID, red privada con Private Link y monitoreo con Azure Monitor y Cost Management.
- Si en la calibración se quiere comparar con un modelo GPT, está en el mismo recurso. Para el código no cambia nada, porque LiteLLM usa alias.
- **Ámbito *Global* y no *US Data Zone*:** a la IA solo se envía código limpio y datos ficticios, sin datos personales. No hay requisito de residencia que justifique el recargo del 10 % de *Data Zone*.

#### Opciones de proveedor: con o sin Batch API

Microsoft Foundry no soporta el **Batch API** de Anthropic, que cobra 50 % menos a cambio de responder de forma asíncrona (hasta 24 horas). El Batch API sí está disponible en la **API directa de Anthropic**. Fuente: [Claude in Microsoft Foundry](https://platform.claude.com/docs/en/build-with-claude/claude-in-microsoft-foundry). El plan contempla tres opciones:

| | A. Solo Foundry | B. Solo API de Anthropic | C. Híbrida |
|---|---|---|---|
| Análisis masivo (agentes) | Foundry, tarifa normal | Batch API (−50 %) | Batch API (−50 %) |
| Agentes de los desarrolladores e interactivo | Foundry | API de Anthropic | Foundry |
| Red | Private Link, sin internet | Salida a internet (HTTPS) con lista de destinos permitidos | Ambas |
| Facturación | Cuenta de Azure | Cuenta de Anthropic | Ambas |
| Datos | Procesados en infraestructura de Azure | Procesados en infraestructura de Anthropic, bajo su acuerdo comercial | Solo código limpio va a Anthropic |

**Recomendación: empezar con A y pasar a C si el volumen lo justifica.**
- Con el alcance actual, el análisis cuesta ≈ USD 27 por pasada. Batch ahorraría ≈ USD 13 por pasada y ≈ USD 40 en todo el presupuesto de análisis: no compensa operar dos proveedores.
- El cambio a C se justifica si el sistema crece (por ejemplo, 300 paquetes) o si se reprocesa muchas veces. Criterio propuesto: cuando el análisis supere ≈ USD 300 por pasada.
- Como el código solo usa alias de LiteLLM, pasar de A a C es un cambio de configuración más el modo batch del orquestador descrito abajo. No hay que reescribir los agentes.

**Qué cambia en la arquitectura si se usa Batch (opciones B y C):**
1. **El orquestador trabaja por lotes.** Arma todas las peticiones de un paso, las envía juntas, espera y recoge los resultados. Ya no es pregunta y respuesta inmediata.
2. **Los lotes siguen el orden de dependencias.** Primero se envía el lote de los paquetes que no llaman a otros; cuando termina, el lote del siguiente nivel, que ya tiene sus fichas. El análisis pasa de minutos a horas, lo cual no es problema porque nadie lo espera en línea.
3. **En batch, los agentes trabajan en una sola llamada.** Un lote no permite el ciclo de "pedir un archivo, leerlo, pedir otro". El orquestador arma todo el contexto antes: el paquete, el DDL y las fichas de dependencias. Los casos que necesiten explorar más se reenvían por la vía normal.
4. **Medición de costos:** el orquestador registra en Langfuse el consumo que reporta cada resultado del lote, para no perder el costo por paquete y por HT.
5. **Red:** la VM necesita salida a internet hacia la API de Anthropic, controlada por firewall con lista de destinos permitidos. La clave se guarda en Azure Key Vault.

Los agentes de los desarrolladores no cambian: son interactivos y siempre usan la vía normal.

#### Componentes y dónde corren

| Componente | Servicio de Azure | Por qué |
|---|---|---|
| Orquestador, LiteLLM y Langfuse | 1 VM Linux D4s v5 (4 vCPU, 16 GB) con Docker Compose | Lo más simple de operar para un equipo de 5 personas, sin Kubernetes. Langfuse documenta Docker Compose para despliegues de baja escala, que es este caso. |
| Modelos | Microsoft Foundry | Ver la decisión anterior |
| PostgreSQL de desarrollo y pruebas | Azure Database for PostgreSQL Flexible Server, Burstable B2ms | Administrado (respaldos, parches) y barato para pruebas |
| Código, HT y pruebas automáticas | Azure DevOps (Repos, Boards, Pipelines) | Un solo lugar para código, HT y CI |
| Conexión con Oracle | VPN sitio a sitio | El extractor necesita leer Oracle desde Azure |
| Control de gasto | Cost Management con presupuesto y alertas sobre el grupo de recursos | Segunda capa de control, además de LiteLLM |

#### Costo mensual del ambiente del proyecto

Precios públicos de Azure, pago por uso, región East US 2, consultados el 2026-12-08 en la [API de precios de Azure](https://prices.azure.com/api/retail/prices). Mes de 730 horas.

| Recurso | Cálculo | USD/mes |
|---|---|---|
| VM D4s v5 Linux | 0,192 × 730 h | ≈ 140 |
| Disco Premium SSD P10 (128 GB) | Tarifa mensual | ≈ 18 |
| PostgreSQL Flexible Server B2ms | 0,136 × 730 h | ≈ 99 |
| Almacenamiento PostgreSQL (128 GB) | 0,115 × 128 GB | ≈ 15 |
| VPN Gateway VpnGw1 + conexión sitio a sitio | (0,19 + 0,015) × 730 h | ≈ 150 (USD 0 si Sysman ya tiene la VPN) |
| Azure DevOps | Plan básico gratis hasta 5 usuarios | 0 |
| Microsoft Foundry | Sin costo fijo; se paga por token | Según sección 7 |
| **Total fijo** | | **≈ USD 270/mes sin VPN nueva · ≈ USD 420 con VPN nueva** |

Optimización simple: programar el apagado automático de la VM y de PostgreSQL fuera del horario laboral (12 h × 22 días) reduce el cómputo a cerca de un tercio, y el total queda en ≈ USD 120/mes sin VPN nueva.

El ambiente de producción de PostgreSQL (tamaño, alta disponibilidad) se dimensiona con las métricas reales de Oracle que deja el piloto. No se estima aquí para no inventar cifras.

---

## 7. Control de costos de IA

### 7.1 Estrategia de modelos: económico, estándar y alto según la tarea

Tarifas oficiales en USD por millón de tokens (entrada / salida), consultadas el 2026-12-08 en [platform.claude.com/docs/en/about-claude/pricing](https://platform.claude.com/docs/en/about-claude/pricing). Se revisan al aprobar el presupuesto.

| Nivel | Modelo | Tarifa | Uso |
|---|---|---|---|
| Sin modelo | Scripts | 0 | Extracción, grafo, limpieza de secretos |
| Económico | Claude Haiku 5.5 (prompts ≤ 100.000 tokens) | 0,10 / 0,50 | Mucho volumen, poca ambigüedad |
| Estándar | Claude Sonnet 5.5 | 2 / 10 | Razonamiento sobre código |
| Alto | Claude Opus 5.5 | 4 / 20 | Pocas llamadas donde un error se propaga |

En Microsoft Foundry se pagan las mismas tarifas por token, facturadas por Azure Marketplace.

Notas de la documentación oficial que afectan el presupuesto:
- **Haiku 5.5 cobra 0,50 / 2,50 si el prompt supera 100.000 tokens.** El orquestador mantiene cada llamada por debajo de ese límite.
- **Caché de prompts:** las lecturas de caché cuestan 0,05× la tarifa de entrada en Sonnet 5.5 y Opus 5.5, y 0,1× en los demás. Reduce mucho el costo de los agentes, que releen el mismo contexto.
- **Batch API (−50 %):** disponible en la API directa de Anthropic, no en Microsoft Foundry. Es una opción del plan (sección 6.1); el presupuesto se calcula sin él, como escenario conservador.
- **Tokenizador:** los modelos 4.7 y posteriores generan cerca de 30 % más tokens para el mismo texto. El supuesto de 10 tokens por línea se verifica en la Fase 0 con el endpoint de conteo de tokens sobre el snapshot real.

| Tarea | Nivel |
|---|---|
| Analista Java | Económico; estándar si el servicio tiene lógica propia |
| Analista PL/SQL, paquete simple (CRUD, < 200 líneas, no crítico) | Económico |
| Analista PL/SQL, paquete normal | Estándar |
| Analista PL/SQL, paquete crítico o complejo (dinero, SQL dinámico, > 2.000 líneas) | Alto |
| Consolidador por proceso | Alto |
| HT, Spec Kit y `VALIDACIONES.md` | Estándar |
| Agente del desarrollador | Estándar; alto bajo demanda |

**Mecanismo**
- **Enrutamiento determinista:** el nivel se asigna con metadatos del inventario (líneas, criticidad, construcciones propias de Oracle), no con otro modelo. Es predecible, auditable y sin costo.
- **Cascada:** si la respuesta no pasa la validación del esquema JSON o el modelo declara confianza baja, se reintenta en el nivel siguiente.
- **Alias en LiteLLM** (`analisis-simple`, `analisis-estandar`, `analisis-critico`): cambiar de modelo o proveedor es un cambio de configuración, no de código.
- **Calibración en el piloto:** los mismos paquetes se procesan con dos niveles y se compara su precisión contra la revisión senior en Langfuse. Cada tarea queda en el nivel más barato que logre ≥ 90 % de precisión.

### 7.2 Costo de construir: análisis con agentes (una pasada completa)

Supuesto de distribución de paquetes PL/SQL: 40 % simples, 50 % normales, 10 % críticos.

| Paso | Supuesto | Entrada (M) | Salida (M) | Nivel | USD |
|---|---|---|---|---|---|
| Analista Java | 200 clases × 300 líneas × 10 tokens/línea × 3 (sobrecarga del agente); 1.000 tokens de salida por clase | 1,8 | 0,2 | Económico | ≈ 0,3 |
| Analista PL/SQL | 120.000 líneas × 10 tokens + 50 % de contexto × 3; 6.000 tokens de salida por paquete | 5,4 | 0,48 | 40/50/10 % | ≈ 11 |
| Consolidador | 16 procesos × 40.000 tokens de fichas; 10.000 de salida | 0,64 | 0,16 | Alto | ≈ 6 |
| HT + Spec Kit | 112 HT × 15.000 de entrada; 6.000 de salida | 1,68 | 0,67 | Estándar | ≈ 10 |
| **Total por pasada** | | **9,5** | **1,5** | | **≈ 27** |

Como referencia, la misma pasada solo con Sonnet 5.5 costaría ≈ USD 34. El ahorro total es moderado; lo importante es que el gasto se concentra donde un error es caro (paquetes críticos y consolidación) y se reduce donde no aporta (Java y paquetes simples).

| Concepto | USD |
|---|---|
| Una pasada completa | ≈ 27 |
| Calibración en el piloto (10 corridas × ~6 % del sistema, con dos niveles) | ≈ 25 |
| Contingencia 50 % (reintentos, cascadas, reprocesos) | ≈ 28 |
| **Presupuesto análisis** | **≈ 80 · tope duro 120** |

El presupuesto usa tarifa estándar sin caché ni Batch API, a propósito: es el escenario conservador. Con la opción híbrida (sección 6.1), la pasada de análisis bajaría a ≈ USD 14.

### 7.3 Costo de construir: implementación con agentes de código

| Supuesto | Valor |
|---|---|
| Consumo por HT (agente lee, escribe, ejecuta pruebas), Sonnet 5.5 | 1,5 M entrada + 60.000 salida → ≈ USD 3,6 |
| 112 HT | ≈ USD 403 |
| Contingencia 50 % (retrabajo) | ≈ USD 202 |
| **Presupuesto implementación** | **≈ USD 605 · tope duro 800** |

**Total del costo de construir con IA: ≈ USD 685, con topes duros que suman USD 920.** Es un monto pequeño frente al costo del equipo; el control no busca ahorrar centavos sino evitar consumos descontrolados, por ejemplo un agente que entra en ciclo.

En la práctica, gran parte de la entrada de un agente de código es contexto repetido que se lee de caché (0,05×), así que el costo real debería quedar por debajo. Se confirma con lo medido en el piloto.

Si el equipo usa licencias por usuario (por ejemplo, Copilot Business) en lugar de API, ese costo se suma por desarrollador y mes según la tarifa vigente.

**Los supuestos se recalibran con datos reales:** al cerrar la Fase 0 con las líneas reales del inventario, y al cerrar el piloto con el costo real por paquete y por HT medido en Langfuse.

### 7.4 Medición, alertas y topes
- **Una clave virtual de LiteLLM por proyecto y etapa** (análisis / implementación), con presupuesto máximo.
- **Etiquetas en Langfuse** por proyecto, proceso y HT → costo por paquete analizado y por HT implementada.
- **Alertas** al 50 % y 80 % del presupuesto; **bloqueo automático** al 100 % (LiteLLM rechaza las llamadas).
- **Segunda capa en Azure:** presupuesto con alertas en Cost Management sobre el grupo de recursos del proyecto, por si algo llama al modelo sin pasar por LiteLLM.
- Revisión semanal del costo por HT frente al supuesto.

### 7.5 Respuesta ante sobreconsumo
1. La clave afectada se bloquea al llegar al tope.
2. Se revisan en Langfuse las trazas más costosas.
3. Se corrige la causa:
   - Agente en ciclo → límite de iteraciones y llamadas a herramientas.
   - Contexto inflado → enviar fichas en vez de código completo.
   - Modelo grande en tareas simples → enrutar al modelo económico.
   - Contexto repetido → caché de prompts.
   - Análisis masivo sin urgencia → pasar a la opción híbrida con Batch API (−50 %).
4. Ampliar el tope solo con aprobación del líder técnico y justificación registrada.

### 7.6 Costo de operar
**No se proponen funciones de IA en producción.** Las reglas quedan en código determinista (Java / PostgreSQL), por lo que el costo de operación de IA del sistema migrado es **USD 0**. Todo el gasto anterior es costo de construir.

---

## 8. Calidad

### 8.1 Criterios de aceptación medibles
| Criterio | Umbral |
|---|---|
| Equivalencia funcional | 100 % de casos de caracterización idénticos a Oracle |
| Ejecución paralela | 0 diferencias en N ciclos, incluido un cierre mensual |
| Rendimiento | p95 y tiempo de lote ≤ 1,2× Oracle |
| Precisión del análisis de IA (piloto) | ≥ 90 % de reglas extraídas confirmadas por la revisión senior |
| Trazabilidad | 100 % de reglas con origen (paquete y líneas) y HT asociada |

### 8.2 Pruebas automatizadas
| Tipo | Qué cubre | Herramienta |
|---|---|---|
| Caracterización | Comportamiento actual de Oracle grabado como referencia | JUnit 5 + Testcontainers (Oracle Free) |
| Unitarias | Reglas de dominio en Java | JUnit 5 |
| Equivalencia | Mismos casos contra Oracle y contra Java + PostgreSQL | JUnit 5 + Testcontainers (ambos motores) |
| PL/pgSQL | Lógica que queda en la base | pgTAP |
| Rendimiento | Lote y operaciones en línea con volumen real | Mediciones en ambiente de pruebas |

### 8.3 Revisión humana
- Pull request obligatorio para todo código generado con IA.
- El desarrollador senior y el líder técnico revisan el 100 % de las fichas del piloto; en los procesos siguientes se revisa una muestra, según la precisión medida.
- Los pull requests del junior los revisa el senior; los del senior, el líder técnico.
- La persona de negocio confirma las reglas críticas en `VALIDACIONES.md`.

---

## 9. Evidencias exigidas antes de autorizar el paso a producción (por proceso)

- [ ] 100 % de casos de caracterización con resultado idéntico entre Oracle y Java + PostgreSQL.
- [ ] 0 diferencias en N ciclos de ejecución paralela, incluido al menos un cierre mensual.
- [ ] Rendimiento p95 y tiempo de lote ≤ 1,2× Oracle.
- [ ] Conciliación de saldos y totales entre ambos motores.
- [ ] Reversión ensayada en ambiente de pruebas (cambio de flag y reejecución en Oracle).
- [ ] Todas las reglas críticas del proceso confirmadas en `VALIDACIONES.md`.
- [ ] HT del proceso cerradas con su DoD.
- [ ] Paquete de evidencias armado por QA.
- [ ] Aprobación de la persona de negocio y del líder técnico.

---

## 10. Documentación

Todo queda **versionado en Git junto al código**, en el repositorio de la migración:

```
migracion-oracle-pg/
 ├── docs/
 │    ├── ARQUITECTURA.md      diagramas de arquitectura, secuencia y despliegue; componentes y ambientes
 │    ├── DECISIONES.md        decisiones técnicas (ADR): Foundry vs Azure OpenAI, Batch API, LangGraph,
 │    │                        niveles de modelo, ubicación de la lógica, elección del piloto
 │    ├── AGENTES.md           ficha de cada agente: entrada, salida, herramientas, modelo, prompt, límites
 │    ├── REGLAS.md            catálogo de reglas de negocio confirmadas, con origen, HT y prueba
 │    ├── INTERFACES.md        esquemas JSON de las fichas, alias de LiteLLM, contratos de los servicios
 │    │                        Java migrados y valores del feature flag
 │    ├── CRITERIOS.md         matriz BD vs Java, criterios de corte
 │    ├── PRUEBAS.md           tipos de prueba, cómo ejecutarlas, qué cubre cada una
 │    ├── COSTOS.md            supuestos, presupuesto, consumo real
 │    └── OPERACION.md         guía de operación: ejecutar el análisis, LiteLLM, Langfuse, feature flags, reversión
 ├── inventario/               grafo, uso real, reporte ora2pg
 ├── fichas/                   salida de los agentes (JSON)
 ├── validaciones/             VALIDACIONES.md por proceso
 ├── specs/<proceso>/<HT>/     spec.md, plan.md, tasks.md
 └── tests/                    caracterización y equivalencia
```

Los prompts versionados viven en Langfuse; las HT en Jira / Azure DevOps, enlazadas a su spec.

---

## 11. Riesgos e incertidumbres

| Riesgo | Mitigación |
|---|---|
| SQL dinámico (`EXECUTE IMMEDIATE`): el análisis estático no ve qué tablas toca | Se marca como duda; se caracteriza con datos reales de ejecución |
| La IA inventa o malinterpreta reglas | Trazabilidad a líneas, revisión senior, pruebas de equivalencia como criterio final |
| Procesos anuales no observados en el uso real | Cruce con el calendario de procesos del negocio |
| Supuestos de costo inexactos | Recalibración al cerrar la Fase 0 y el piloto; topes duros |
| Respuestas lentas del negocio | La validación no bloquea el desarrollo, solo el corte |

---

## 12. Mejoras futuras

- Formulario para el negocio generado desde `VALIDACIONES.md` y contraste automático de respuestas contra HT y pruebas.
- Conjunto de evaluación en Langfuse para medir cada versión de prompt antes de usarla.
- Replicación continua de datos de Oracle a PostgreSQL para procesos en línea (los que no son por lote).
- Publicar las herramientas de consulta (grafo, fichas) por MCP para que el agente de cada desarrollador las use, o exponer los agentes por A2A si otros equipos los necesitan.
