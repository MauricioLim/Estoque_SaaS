// Rotas do app. As telas abaixo são PROVISÓRIAS: as reais entram na T5 (login,
// criar conta, início) e na T6 (usuários).
import { BrowserRouter, Link, Navigate, Route, Routes } from 'react-router'
import { SessaoProvider, useSessao } from './sessao/SessaoContext'
import RotaPrivada from './sessao/RotaPrivada'
import RotaPublica from './sessao/RotaPublica'

function Provisoria({ titulo }: { titulo: string }) {
  return (
    <main className="pagina">
      <h1>{titulo}</h1>
      <p>Tela provisória.</p>
    </main>
  )
}

function LoginProvisorio() {
  const { aviso } = useSessao()
  return (
    <main className="pagina">
      <h1>Entrar</h1>
      {aviso && <p role="status">{aviso}</p>}
      <p>Tela provisória.</p>
      <Link to="/criar-conta">Criar conta</Link>
    </main>
  )
}

function InicioProvisorio() {
  const { me, sair } = useSessao()
  return (
    <main className="pagina">
      <h1>{me?.empresa.nome}</h1>
      <p>Olá, {me?.usuario.nome}.</p>
      <p>Tela provisória.</p>
      <button type="button" onClick={sair}>
        Sair
      </button>
    </main>
  )
}

export default function App() {
  return (
    <SessaoProvider>
      <BrowserRouter>
        <Routes>
          <Route element={<RotaPublica />}>
            <Route path="/login" element={<LoginProvisorio />} />
            <Route path="/criar-conta" element={<Provisoria titulo="Criar conta" />} />
          </Route>
          <Route element={<RotaPrivada />}>
            <Route path="/" element={<InicioProvisorio />} />
            <Route path="/usuarios" element={<Provisoria titulo="Usuários" />} />
            <Route path="/usuarios/novo" element={<Provisoria titulo="Novo usuário" />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </SessaoProvider>
  )
}
