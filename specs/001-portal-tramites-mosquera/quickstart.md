# Quickstart: validar el portal de trámites

Guía completa de operación y guion de la demo: [Desafio-B/docs/OPERACION.md](../../Desafio-B/docs/OPERACION.md).

## Levantar

```bash
cd Desafio-B
docker compose up --build        # http://localhost:8080
```

Cuentas de demostración (contraseña `Demo2026*`): `ana.demo@demo.mosquera.test` y
`bruno.demo@demo.mosquera.test` (ciudadanos), `laura.funcionaria@demo.mosquera.test` (funcionaria).

## Probar

```bash
cd Desafio-B/backend
./mvnw verify                    # frontend + unitarias + integración (requiere Docker)
```

## Escenarios de validación

| Escenario | Criterio | Manual | Automatizado |
|---|---|---|---|
| Radicar con anexo y obtener radicado | SC-002, HU1 | Ana → Nueva solicitud | `RadicacionIT` |
| Radicar sin anexo, con anexo inválido o con predio ajeno | SC-003 | Ana sin adjuntar; Bruno con `MOSQ-DEMO-0001` | `RadicacionIT`, `ValidadorAnexosTest` |
| Consultar estado e historial | HU2, SC-007 | Ana → Mis solicitudes | `ConsultaSolicitudIT` |
| Acceso restringido | SC-004 | Bruno abre el radicado de Ana; Ana abre la bandeja | `SeguridadIT`, `ConsultaSolicitudIT` |
| En revisión → Aprobada o Rechazada con fecha de revisión | HU3, SC-005 | Laura en la bandeja | `RevisionSolicitudIT`, `SolicitudTransicionesTest` |
| Confirmación de pago duplicada | SC-006 | Pasarela simulada → Reenviar | `ConfirmacionPagoIT`, `RecorridoHttpIT` |
| Reproducibilidad desde cero | SC-008 | `docker compose down -v` y `up --build` | CI (`.github/workflows/ci-desafio-b.yml`) |
