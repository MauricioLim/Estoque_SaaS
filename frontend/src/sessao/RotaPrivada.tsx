import { Navigate, Outlet } from 'react-router'
import { MENSAGENS } from '../api/cliente'
import Carregando from '../componentes/Carregando'
import SemConexao from '../componentes/SemConexao'
import { useSessao } from './SessaoContext'

/** Só deixa passar com sessão e /api/me carregado. */
export default function RotaPrivada() {
  const { token, me, estado, carregarMe, sair } = useSessao()

  if (!token || estado === 'sem-sessao') return <Navigate to="/login" replace />

  const tentarDeNovo = () => {
    carregarMe().catch(() => {})
  }

  // Sem conexão ou erro na carga inicial: não encerra a sessão (RN21, RN22).
  // "Sair" fica disponível: é aqui que cai quem abre o app sem internet.
  if (estado === 'sem-conexao') return <SemConexao aoTentarDeNovo={tentarDeNovo} aoSair={sair} />
  if (estado === 'erro') {
    return <SemConexao aoTentarDeNovo={tentarDeNovo} mensagem={MENSAGENS.inesperado} aoSair={sair} />
  }
  if (!me) return <Carregando />

  return <Outlet />
}
