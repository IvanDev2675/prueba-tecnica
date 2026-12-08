import { Route, Routes } from 'react-router'
import { RedireccionInicio } from './auth/RedireccionInicio'
import { RutaProtegida } from './auth/RutaProtegida'
import { Layout } from './components/Layout'
import { DetalleSolicitud } from './pages/ciudadano/DetalleSolicitud'
import { MisSolicitudes } from './pages/ciudadano/MisSolicitudes'
import { NuevaSolicitud } from './pages/ciudadano/NuevaSolicitud'
import { Bandeja } from './pages/funcionario/Bandeja'
import { DetalleFuncionario } from './pages/funcionario/DetalleFuncionario'
import { Ingresar } from './pages/Ingresar'
import { NoEncontrado } from './pages/NoEncontrado'
import { PasarelaSimulada } from './pages/pasarela/PasarelaSimulada'

export function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<RedireccionInicio />} />
        <Route path="ingresar" element={<Ingresar />} />

        <Route element={<RutaProtegida rol="CIUDADANO" />}>
          <Route path="ciudadano/solicitudes" element={<MisSolicitudes />} />
          <Route path="ciudadano/solicitudes/nueva" element={<NuevaSolicitud />} />
          <Route path="ciudadano/solicitudes/:radicado" element={<DetalleSolicitud />} />
        </Route>

        <Route element={<RutaProtegida rol="FUNCIONARIO" />}>
          <Route path="funcionario/bandeja" element={<Bandeja />} />
          <Route path="funcionario/solicitudes/:radicado" element={<DetalleFuncionario />} />
        </Route>

        <Route path="*" element={<NoEncontrado />} />
      </Route>

      {/* La pasarela simulada tiene su propio marco visual, distinto del portal. */}
      <Route element={<RutaProtegida rol="CIUDADANO" />}>
        <Route path="pasarela-simulada" element={<PasarelaSimulada />} />
      </Route>
    </Routes>
  )
}
