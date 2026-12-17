// Rotas do app.
import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import { SessaoProvider } from './sessao/SessaoContext'
import RotaPrivada from './sessao/RotaPrivada'
import RotaPublica from './sessao/RotaPublica'
import CriarConta from './telas/CriarConta'
import Inicio from './telas/Inicio'
import Login from './telas/Login'
import NovoUsuario from './telas/NovoUsuario'
import Usuarios from './telas/Usuarios'

export default function App() {
  return (
    <SessaoProvider>
      <BrowserRouter>
        <Routes>
          <Route element={<RotaPublica />}>
            <Route path="/login" element={<Login />} />
            <Route path="/criar-conta" element={<CriarConta />} />
          </Route>
          <Route element={<RotaPrivada />}>
            <Route path="/" element={<Inicio />} />
            <Route path="/usuarios" element={<Usuarios />} />
            <Route path="/usuarios/novo" element={<NovoUsuario />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </SessaoProvider>
  )
}
