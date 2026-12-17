import { Link } from 'react-router'

export default function SemPermissao() {
  return (
    <main className="pagina">
      <p role="alert">Você não tem permissão para acessar esta tela</p>
      <Link to="/">Voltar para o início</Link>
    </main>
  )
}
