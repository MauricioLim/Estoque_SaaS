import { Link } from 'react-router'
import { MENSAGENS } from '../api/cliente'

interface Props {
  aoTentarDeNovo: () => void
  /** Padrão: o texto de sem conexão (RN21). A RotaPrivada usa o de erro inesperado (RN22). */
  mensagem?: string
  /**
   * Se informado, mostra também "Sair": num aparelho compartilhado sem internet,
   * a pessoa consegue encerrar a sessão sem depender da API.
   */
  aoSair?: () => void
  /** Mostra o link "Voltar para o início" (telas internas, como Usuários). */
  linkInicio?: boolean
}

export default function SemConexao({
  aoTentarDeNovo,
  mensagem = MENSAGENS['sem-conexao'],
  aoSair,
  linkInicio = false,
}: Props) {
  return (
    <main className="pagina">
      <p role="alert">{mensagem}</p>
      <div className="acoes-empilhadas">
        <button type="button" className="botao-largo" onClick={aoTentarDeNovo}>
          Tentar de novo
        </button>
        {aoSair && (
          <button type="button" className="botao-secundario botao-largo" onClick={aoSair}>
            Sair
          </button>
        )}
      </div>
      {linkInicio && (
        <p>
          <Link to="/">Voltar para o início</Link>
        </p>
      )}
    </main>
  )
}
