import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { ErroApi, MENSAGENS } from '../api/cliente'
import Carregando from '../componentes/Carregando'
import SemConexao from '../componentes/SemConexao'
import { useSessao } from '../sessao/SessaoContext'

type Estado = { tipo: 'carregando' } | { tipo: 'pronto' } | { tipo: 'erro'; erro: ErroApi }

/**
 * Consulta /api/me sempre que é montada (RN6): um funcionário desativado sai aqui.
 * Em falha, mostra o aviso no lugar dos dados, sem encerrar a sessão (RN21, RN22).
 */
export default function Inicio() {
  const { me, carregarMe, sair } = useSessao()
  const [estado, setEstado] = useState<Estado>({ tipo: 'carregando' })
  const [tentativa, setTentativa] = useState(0)

  useEffect(() => {
    let ativo = true
    carregarMe()
      .then(() => {
        if (ativo) setEstado({ tipo: 'pronto' })
      })
      .catch((e: unknown) => {
        if (!ativo) return
        const erro = e instanceof ErroApi ? e : new ErroApi('inesperado')
        // 401: o cliente já encerrou a sessão e a RotaPrivada leva ao login com o aviso.
        if (erro.tipo === 'sessao-encerrada') return
        setEstado({ tipo: 'erro', erro })
      })
    return () => {
      ativo = false
    }
  }, [carregarMe, tentativa])

  function tentarDeNovo() {
    setEstado({ tipo: 'carregando' })
    setTentativa((t) => t + 1)
  }

  if (estado.tipo === 'erro') {
    // "Sair" aqui também: sem internet, um aparelho compartilhado ainda consegue encerrar a sessão.
    return estado.erro.tipo === 'sem-conexao' ? (
      <SemConexao aoTentarDeNovo={tentarDeNovo} aoSair={sair} />
    ) : (
      <SemConexao aoTentarDeNovo={tentarDeNovo} mensagem={MENSAGENS.inesperado} aoSair={sair} />
    )
  }
  if (estado.tipo === 'carregando' || !me) return <Carregando />

  return (
    <main className="pagina">
      <h1>{me.empresa.nome}</h1>
      <p>Olá, {me.usuario.nome}.</p>

      <nav aria-label="Menu principal" className="menu">
        {/* Só conveniência: quem protege é o 403 da API (RN9). */}
        {me.usuario.papel === 'DONO' && (
          <Link to="/usuarios" className="botao-link">
            Usuários
          </Link>
        )}
      </nav>

      <button type="button" className="botao-secundario botao-largo" onClick={sair}>
        Sair
      </button>
    </main>
  )
}
