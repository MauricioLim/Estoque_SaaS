// Rotas do app. As telas de usuários ainda são PROVISÓRIAS: as reais entram na T6.
import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import { SessaoProvider } from './sessao/SessaoContext'
import RotaPrivada from './sessao/RotaPrivada'
import RotaPublica from './sessao/RotaPublica'
import CriarConta from './telas/CriarConta'
import Inicio from './telas/Inicio'
import Login from './telas/Login'

function Provisoria({ titulo }: { titulo: string }) {
  return (
    <main className="pagina">
      <h1>{titulo}</h1>
      <p>Tela provisória.</p>
    </main>
  )
}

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
            <Route path="/usuarios" element={<Provisoria titulo="Usuários" />} />
            <Route path="/usuarios/novo" element={<Provisoria titulo="Novo usuário" />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </SessaoProvider>
  )
}
