import { MENSAGENS } from '../api/cliente'

interface Props {
  aoTentarDeNovo: () => void
  /** Padrão: o texto de sem conexão (RN21). A RotaPrivada usa o de erro inesperado (RN22). */
  mensagem?: string
}

export default function SemConexao({ aoTentarDeNovo, mensagem = MENSAGENS['sem-conexao'] }: Props) {
  return (
    <main className="pagina">
      <p role="alert">{mensagem}</p>
      <button type="button" onClick={aoTentarDeNovo}>
        Tentar de novo
      </button>
    </main>
  )
}
