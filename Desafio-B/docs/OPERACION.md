# Guía de operación — Portal de trámites de Mosquera (prototipo)

Datos y trámite ficticios. Todo se ejecuta localmente; la ruta a Azure está en la sección 9.

## 1. Requisitos

| Para | Necesita |
|---|---|
| Ver la demo | Docker Desktop (o Docker Engine con Compose v2). Nada más. |
| Ejecutar las pruebas | Java 17 y Docker en ejecución (Testcontainers crea PostgreSQL). Maven y Node los descarga el build. |
| Desarrollar el frontend con recarga en caliente | Node 22 (opcional) |

## 2. Levantar la demo

```bash
cd Desafio-B
docker compose up --build
```

Abrir **http://localhost:8080**. La primera construcción descarga dependencias y tarda varios
minutos; las siguientes son más rápidas. Flyway crea el esquema y los datos de demostración al
arrancar.

| Cuenta (contraseña `Demo2026*`) | Rol | Datos |
|---|---|---|
| `ana.demo@demo.mosquera.test` | Ciudadana | Predios `MOSQ-DEMO-0001` y `MOSQ-DEMO-0002` |
| `bruno.demo@demo.mosquera.test` | Ciudadano | Predio `MOSQ-DEMO-0003` |
| `laura.funcionaria@demo.mosquera.test` | Funcionaria | Bandeja de todas las solicitudes |

| Operación | Comando |
|---|---|
| Detener | `docker compose down` |
| Detener y borrar datos y anexos | `docker compose down -v` |
| Usar otro puerto (8080 ocupado) | `PORTAL_PUERTO=9090 docker compose up --build` · PowerShell: `$env:PORTAL_PUERTO=9090; docker compose up --build` |
| Ver registros | `docker compose logs -f app` |
| Estado de salud | http://localhost:8080/actuator/health |

## 3. Guion de la demostración (20 minutos)

| Min | Paso | Qué demuestra |
|---|---|---|
| 0-2 | Aplicación levantada desde cero con `docker compose up --build`; estado de salud en verde. | Reproducibilidad |
| 2-6 | **Ana** ingresa y crea una nueva solicitud: escribe el número predial `MOSQ-DEMO-0002` (o lo selecciona), llena el formulario, intenta enviar **sin anexo** y ve el error; adjunta un PDF y envía. Obtiene el radicado `MOS-AAAA-NNNNNN`. | Recorrido mínimo y anexo obligatorio |
| 6-8 | Ana abre el detalle: estado **Radicada**, historial, liquidación pendiente. | Consulta del estado |
| 8-11 | **Acceso restringido.** Bruno pega en el navegador `/ciudadano/solicitudes/<radicado de Ana>` y ve "No encontramos una solicitud con ese radicado en su cuenta". Bruno intenta radicar sobre `MOSQ-DEMO-0001` (predio de Ana) y se rechaza. Ana intenta abrir `/funcionario/bandeja` y no tiene permiso. | Rúbrica: acceso restringido |
| 11-14 | Ana paga en la **pasarela simulada**: *Aprobar pago* → `APLICADA`. Luego *Reenviar la misma confirmación* → `duplicada: sí`. En el detalle, el pago aparece verificado con **una sola** actuación de pago. Alternativa por consola: sección 3.1. | Rúbrica: confirmación duplicada |
| 14-17 | **Laura** abre la bandeja, filtra Radicada, ve el pago verificado, **Inicia revisión** → En revisión; **Aprueba** → Aprobada con fecha de revisión. En otra solicitud, rechazar sin motivo muestra error; con motivo queda Rechazada. | Recorrido del funcionario y transiciones |
| 17-18 | Ana ve Aprobada, la fecha de revisión y el historial. | Consulta actualizada |
| 18-20 | `./mvnw verify` (o la última ejecución en CI) y la bitácora de IA con los dos errores atrapados por pruebas. | Calidad y uso de IA |

### 3.1 Confirmación duplicada por consola

Con la demo levantada y una solicitud radicada, se envía dos veces la misma confirmación firmada.
Hay que reemplazar la referencia por la de la solicitud, que aparece en el detalle.

**PowerShell**

```powershell
$secreto = 'secreto-demo-solo-local'
$cuerpo = '{"transaccionId":"TX-CONSOLA-1","referencia":"PAG-2026-000001","valor":125000.00,"moneda":"COP","resultado":"APROBADA","fechaTransaccion":"2026-12-08T20:10:00Z"}'
$hmac = [System.Security.Cryptography.HMACSHA256]::new([Text.Encoding]::UTF8.GetBytes($secreto))
$firma = 'sha256=' + (($hmac.ComputeHash([Text.Encoding]::UTF8.GetBytes($cuerpo)) | ForEach-Object { $_.ToString('x2') }) -join '')
1..2 | ForEach-Object { Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/pagos/confirmaciones' -ContentType 'application/json' -Headers @{ 'X-Firma-Pasarela' = $firma } -Body $cuerpo }
```

**Bash**

```bash
SECRETO='secreto-demo-solo-local'
CUERPO='{"transaccionId":"TX-CONSOLA-1","referencia":"PAG-2026-000001","valor":125000.00,"moneda":"COP","resultado":"APROBADA","fechaTransaccion":"2026-12-08T20:10:00Z"}'
FIRMA="sha256=$(printf '%s' "$CUERPO" | openssl dgst -sha256 -hmac "$SECRETO" | sed 's/^.* //')"
for i in 1 2; do curl -s -X POST http://localhost:8080/api/pagos/confirmaciones \
  -H 'Content-Type: application/json' -H "X-Firma-Pasarela: $FIRMA" -d "$CUERPO"; echo; done
```

La primera respuesta trae `"resultado":"APLICADA","duplicada":false` y la segunda
`"resultado":"APLICADA","duplicada":true`. Si la liquidación ya estaba pagada (por ejemplo, desde la
pasarela simulada), el resultado es `NOVEDAD` con motivo `PAGO_ADICIONAL`, y el reenvío también sale
con `duplicada: true`. En la base queda un solo pago:

```bash
docker compose exec db psql -U tramites -d tramites -c \
  "select resultado_procesamiento, count(*) from confirmacion_pago where transaccion_id = 'TX-CONSOLA-1' group by 1;"
```

## 4. Configuración

Todo se configura por variables de entorno (NFR-007). Los valores por defecto sirven **solo** para
la demo local.

| Variable | Uso | Valor de la demo |
|---|---|---|
| `PORTAL_DB_URL`, `PORTAL_DB_USUARIO`, `PORTAL_DB_CONTRASENA` | Conexión a PostgreSQL | Contenedor `db` |
| `PORTAL_PASARELA_SECRETO` | Secreto HMAC compartido con la pasarela | `secreto-demo-solo-local` |
| `PORTAL_ANEXOS_DIR` | Carpeta privada de anexos | Volumen `anexos` |
| `PORTAL_LIQUIDACION_VALOR` | Valor ficticio del trámite | `125000.00` |
| `PORTAL_FLYWAY_UBICACIONES` | Scripts a aplicar; en producción solo `classpath:db/migration` | Esquema + datos de demo |
| `PORTAL_PASARELA_SIMULADA` | Activa el simulador; `false` en producción | `true` |
| `PORTAL_URL_WEBHOOK` | URL a la que el simulador envía la confirmación | `http://localhost:8080/api/pagos/confirmaciones` |
| `PORTAL_COOKIE_SEGURA` | Cookie de sesión solo por HTTPS; `true` en producción | `false` |
| `PORTAL_PUERTO` | Puerto publicado por Docker Compose | `8080` |

## 5. Desarrollo local

```bash
# Base de datos de desarrollo
docker run -d --name tramites-db-dev -e POSTGRES_DB=tramites -e POSTGRES_USER=tramites \
  -e POSTGRES_PASSWORD=tramites-demo-local -p 55432:5432 postgres:17-alpine

# Backend (sin compilar el frontend)
cd Desafio-B/backend
PORTAL_DB_URL=jdbc:postgresql://localhost:55432/tramites ./mvnw spring-boot:run -DskipFrontend=true

# Frontend con recarga en caliente (otra terminal); /api se redirige a localhost:8080
cd Desafio-B/frontend
npm install
npm run dev
```

En Windows: `mvnw.cmd`, y las variables con `$env:NOMBRE='valor'`.

## 6. Pruebas

`./mvnw verify` desde `Desafio-B/backend` ejecuta las pruebas del frontend, las unitarias y las de
integración contra PostgreSQL real. Detalle en [PRUEBAS.md](PRUEBAS.md).

## 7. Monitoreo y soporte

- **Salud**: `/actuator/health` (incluye las sondas `liveness` y `readiness` para Azure Container Apps).
- **Registros**: sin contenido de anexos ni datos personales completos; los errores internos se
  registran con su traza en el servidor y al usuario solo le llega un mensaje genérico.
- **Novedades de pago para conciliar**:

```sql
select recibida_en, transaccion_id, referencia, valor, motivo_novedad
from confirmacion_pago
where resultado_procesamiento = 'NOVEDAD'
order by recibida_en desc;
```

- **Historial de una solicitud** (evidencia del trámite):

```sql
select a.fecha, a.accion, a.estado_anterior, a.estado_nuevo, a.actor_rol, a.observacion
from actuacion a join solicitud s on s.id = a.solicitud_id
where s.radicado = 'MOS-2026-000001'
order by a.fecha, a.id;
```

## 8. Respaldo y restauración

| Ambiente | Base de datos | Anexos |
|---|---|---|
| Local | `docker compose exec db pg_dump -U tramites tramites > respaldo.sql` | Copia del volumen `anexos` |
| Azure | Respaldos automáticos y restauración a un punto en el tiempo de PostgreSQL Flexible Server | Blob Storage con versionado y eliminación temporal |

Antes de producción se ensaya una restauración completa: base y anexos del mismo instante (sección
9 del plan).

## 9. Ruta a Azure (referencia; no desplegado)

1. Grupo de recursos con Container Registry, Container Apps, PostgreSQL Flexible Server (red
   privada), Storage Account (anexos), Key Vault y Application Insights.
2. El pipeline ejecuta `./mvnw verify`, construye la imagen con el `Dockerfile` y la publica en el
   registro con la versión del commit.
3. Container Apps toma los secretos de Key Vault con identidad administrada y define
   `PORTAL_FLYWAY_UBICACIONES=classpath:db/migration`, `PORTAL_PASARELA_SIMULADA=false` y
   `PORTAL_COOKIE_SEGURA=true`.
4. Pendiente antes de producción: implementar `AlmacenamientoAnexos` sobre Blob Storage (la
   interfaz ya existe), el proveedor de identidad real y la pasarela real.

## 10. Solución de problemas

| Síntoma | Causa probable | Acción |
|---|---|---|
| `port is already allocated` | El puerto 8080 está en uso | Usar `PORTAL_PUERTO` (sección 2) |
| Las pruebas de integración fallan al iniciar | Docker no está en ejecución | Iniciar Docker Desktop |
| "La página expiró" al enviar un formulario | Falta o venció el token CSRF | Recargar la página |
| El simulador responde un error al pagar | `PORTAL_URL_WEBHOOK` no apunta al portal | Revisar la variable en `docker-compose.yml` |
| Se quiere empezar de cero | Datos de demos anteriores | `docker compose down -v` |
