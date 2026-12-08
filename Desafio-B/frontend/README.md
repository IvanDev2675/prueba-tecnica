# Frontend · Portal de trámites de Mosquera (ficticio)

SPA en React 19 + TypeScript + Vite + Tailwind CSS v4. Consume la API descrita en
[`specs/001-portal-tramites-mosquera/contracts/api.md`](../../specs/001-portal-tramites-mosquera/contracts/api.md).
Las reglas del trámite las aplica el backend; aquí solo se valida para mejorar la experiencia.

## Comandos

```powershell
npm ci          # instala exactamente lo del package-lock.json
npm run dev     # servidor de desarrollo; /api se redirige a http://localhost:8080
npm run lint    # oxlint
npm test        # Vitest + Testing Library (jsdom)
npm run build   # tsc -b + vite build → dist/
```

Requiere Node 22. El build de Maven del backend ejecuta `npm ci`, `npm run build` y `npm test`.

## Estructura

```text
src/
  api/          cliente HTTP (cookies, CSRF, problem+json), tipos del contrato y servicios
  auth/         sesión, rutas protegidas por rol y redirección inicial
  components/   layout, badges, línea de tiempo, pasos de estado y piezas de formulario
  pages/        ingreso, ciudadano, funcionario, pasarela simulada y páginas de error
  formato.ts    fechas en hora de Bogotá, pesos colombianos y etiquetas en español
```

## Rutas

| Ruta | Rol |
|---|---|
| `/ingresar` | Público |
| `/ciudadano/solicitudes`, `/ciudadano/solicitudes/nueva`, `/ciudadano/solicitudes/:radicado` | Ciudadano |
| `/funcionario/bandeja`, `/funcionario/solicitudes/:radicado` | Funcionario |
| `/pasarela-simulada?referencia=&valor=&radicado=` | Ciudadano |

Cuentas de demostración (contraseña `Demo2026*`): `ana.demo@demo.mosquera.test`,
`bruno.demo@demo.mosquera.test` y `laura.funcionaria@demo.mosquera.test`.
