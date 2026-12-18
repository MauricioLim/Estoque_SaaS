import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { ErroApi, MENSAGENS } from '../api/cliente'
import type { UsuarioResponse } from '../api/tipos'
import { desativar, listar, reativar } from '../api/usuarios'
import Aviso from '../componentes/Aviso'
import Carregando from '../componentes/Carregando'
import SemConexao from '../componentes/SemConexao'
import SemPermissao from '../componentes/SemPermissao'
import { useEnvioUnico } from '../componentes/useEnvioUnico'
import { useSessao } from '../sessao/SessaoContext'

/** Estado enviado pelo NovoUsuario ao voltar para a lista depois de um 201. */
export interface EstadoListaUsuarios {
  cadastrado: true
}

const AVISO_CADASTRADO = 'Funcionário cadastrado. Passe o e-mail e a senha para ele.'

type Estado =
  | { tipo: 'carregando' }
  | { tipo: 'pronto'; usuarios: UsuarioResponse[] }
  | { tipo: 'sem-permissao' }
  | { tipo: 'erro'; erro: ErroApi }

const NOME_PAPEL: Record<UsuarioResponse['papel'], string> = {
  DONO: 'Dono',
  FUNCIONARIO: 'Funcionário',
}

function textoConfirmacao(nome: string): string {
  return `Desativar ${nome}? Essa pessoa não vai mais conseguir entrar no sistema. Você pode reativar depois.`
}

function veioDoCadastro(estado: unknown): boolean {
  return !!estado && typeof estado === 'object' && (estado as Partial<EstadoListaUsuarios>).cadastrado === true
}

/** Lista de usuários da empresa (só DONO). Quem protege de verdade é o 403 da API (RN9). */
export default function Usuarios() {
  const { me } = useSessao()
  const ehDono = me?.usuario.papel === 'DONO'

  // Se não é DONO, nem chama a API (RN10): só mostra "sem permissão".
  if (!ehDono) return <SemPermissao />
  return <ListaUsuarios />
}

function ListaUsuarios() {
  const location = useLocation()
  const navigate = useNavigate()
  const { sair } = useSessao()
  const [estado, setEstado] = useState<Estado>({ tipo: 'carregando' })
  const [avisoSucesso, setAvisoSucesso] = useState<string | null>(() =>
    veioDoCadastro(location.state) ? AVISO_CADASTRADO : null,
  )
  const [erroTopo, setErroTopo] = useState<string | null>(null)
  const [emAndamento, setEmAndamento] = useState<number | null>(null)
  const { enviando, enviar } = useEnvioUnico()

  // Só a resposta da última carga vale; nada é aplicado depois de sair da tela.
  const ultimaCarga = useRef(0)
  const montado = useRef(true)

  useEffect(() => {
    montado.current = true
    return () => {
      montado.current = false
    }
  }, [])

  // Tira o aviso do histórico: recarregar a página ou voltar não mostra de novo.
  useEffect(() => {
    if (veioDoCadastro(location.state)) {
      navigate(location.pathname, { replace: true, state: null })
    }
  }, [location.state, location.pathname, navigate])

  /** GET /api/usuarios. Em falha, troca a tela pelo aviso de erro (não mostra dados antigos, RN21). */
  const carregar = useCallback(async (): Promise<void> => {
    const minhaCarga = ++ultimaCarga.current
    try {
      const usuarios = await listar()
      if (montado.current && minhaCarga === ultimaCarga.current) setEstado({ tipo: 'pronto', usuarios })
    } catch (e) {
      if (!montado.current || minhaCarga !== ultimaCarga.current) return
      const erro = e instanceof ErroApi ? e : new ErroApi('inesperado')
      // 401: o cliente já encerrou a sessão e a RotaPrivada leva ao login.
      if (erro.tipo === 'sessao-encerrada') return
      if (erro.tipo === 'sem-permissao') setEstado({ tipo: 'sem-permissao' })
      else setEstado({ tipo: 'erro', erro })
    }
  }, [])

  useEffect(() => {
    void carregar()
  }, [carregar])

  function tentarDeNovo() {
    setErroTopo(null)
    setEstado({ tipo: 'carregando' })
    void carregar()
  }

  function executar(usuario: UsuarioResponse, acao: 'desativar' | 'reativar') {
    void enviar(async () => {
      // Cancelar não envia nada (RN14). O confirm fica dentro da trava: um segundo toque não abre outro.
      if (acao === 'desativar' && !window.confirm(textoConfirmacao(usuario.nome))) return

      setAvisoSucesso(null)
      setErroTopo(null)
      setEmAndamento(usuario.id)
      try {
        if (acao === 'desativar') await desativar(usuario.id)
        else await reativar(usuario.id)
        await carregar()
      } catch (e) {
        if (!montado.current) return
        const erro = e instanceof ErroApi ? e : new ErroApi('inesperado')
        if (erro.tipo === 'sessao-encerrada') return
        if (erro.tipo === 'sem-permissao') {
          setEstado({ tipo: 'sem-permissao' })
          return
        }
        // 409 (dono não pode ser desativado) e 404 trazem a mensagem da API; sem conexão e
        // erro inesperado, o texto padrão. A lista é recarregada para mostrar a situação real.
        setErroTopo(erro.message)
        if (erro.tipo === 'conflito' || erro.tipo === 'nao-encontrado') await carregar()
      } finally {
        if (montado.current) setEmAndamento(null)
      }
    })
  }

  if (estado.tipo === 'sem-permissao') return <SemPermissao />
  if (estado.tipo === 'carregando') return <Carregando />
  if (estado.tipo === 'erro') {
    // Saídas além de "Tentar de novo" (B3): voltar ao início e sair, como no Início e na RotaPrivada.
    return (
      <SemConexao
        aoTentarDeNovo={tentarDeNovo}
        mensagem={estado.erro.tipo === 'sem-conexao' ? MENSAGENS['sem-conexao'] : MENSAGENS.inesperado}
        aoSair={sair}
        linkInicio
      />
    )
  }

  const { usuarios } = estado
  const semFuncionarios = !usuarios.some((u) => u.papel !== 'DONO')

  return (
    <main className="pagina">
      <p>
        <Link to="/">Voltar para o início</Link>
      </p>
      <h1>Usuários</h1>

      {avisoSucesso && <Aviso tipo="sucesso">{avisoSucesso}</Aviso>}
      {erroTopo && <Aviso tipo="erro">{erroTopo}</Aviso>}

      {/* RN12: com só o dono, o texto aparece junto do botão de cadastrar. */}
      {semFuncionarios && <p className="texto-suave">Você ainda não cadastrou funcionários</p>}
      <Link to="/usuarios/novo" className="botao-link bloco">
        Cadastrar funcionário
      </Link>

      <ul className="lista-cartoes" aria-label="Usuários da empresa">
        {usuarios.map((u) => {
          const podeDesativar = u.ativo && u.papel !== 'DONO'
          const podeReativar = !u.ativo
          const esteEmAndamento = emAndamento === u.id
          return (
            <li key={u.id} className="cartao">
              <p className="cartao-titulo">{u.nome}</p>
              <p className="cartao-linha">{u.email}</p>
              <p className="cartao-linha">
                <span className="etiqueta">{NOME_PAPEL[u.papel] ?? u.papel}</span>{' '}
                <span className={u.ativo ? 'etiqueta etiqueta-ativo' : 'etiqueta etiqueta-inativo'}>
                  {u.ativo ? 'Ativo' : 'Inativo'}
                </span>
              </p>
              {podeDesativar && (
                <button
                  type="button"
                  className="botao-secundario botao-largo"
                  disabled={enviando}
                  aria-label={`Desativar ${u.nome}`}
                  onClick={() => executar(u, 'desativar')}
                >
                  {esteEmAndamento ? 'Desativando...' : 'Desativar'}
                </button>
              )}
              {podeReativar && (
                <button
                  type="button"
                  className="botao-largo"
                  disabled={enviando}
                  aria-label={`Reativar ${u.nome}`}
                  onClick={() => executar(u, 'reativar')}
                >
                  {esteEmAndamento ? 'Reativando...' : 'Reativar'}
                </button>
              )}
            </li>
          )
        })}
      </ul>
    </main>
  )
}
