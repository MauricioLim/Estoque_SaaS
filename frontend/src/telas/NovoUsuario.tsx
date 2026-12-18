import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { ErroApi } from '../api/cliente'
import { separarErros } from '../api/erros'
import { criar } from '../api/usuarios'
import Aviso from '../componentes/Aviso'
import Campo from '../componentes/Campo'
import CampoSenha from '../componentes/CampoSenha'
import SemPermissao from '../componentes/SemPermissao'
import { useEnvioUnico } from '../componentes/useEnvioUnico'
import { useSessao } from '../sessao/SessaoContext'
import { aparar, focarPrimeiroErro, validarNovoUsuario, type ErrosCampos } from '../validacao'
import type { EstadoListaUsuarios } from './Usuarios'

const CAMPOS = ['nome', 'email', 'senha'] as const
const EMAIL_JA_CADASTRADO = 'E-mail já cadastrado'

/** Cadastro de funcionário (só DONO). A API sempre cria com papel FUNCIONARIO. */
export default function NovoUsuario() {
  const { me } = useSessao()
  if (me?.usuario.papel !== 'DONO') return <SemPermissao />
  return <FormularioNovoUsuario />
}

function FormularioNovoUsuario() {
  const navigate = useNavigate()
  const [nome, setNome] = useState('')
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erros, setErros] = useState<ErrosCampos>({})
  const [erroTopo, setErroTopo] = useState<string | null>(null)
  const [semPermissao, setSemPermissao] = useState(false)
  const { enviando, enviar } = useEnvioUnico()

  function limparErro(campo: string) {
    setErros(({ [campo]: _removido, ...resto }) => resto)
  }

  function aoEnviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    void enviar(async () => {
      setErroTopo(null)

      const dados = { nome, email, senha }
      const locais = validarNovoUsuario(dados)
      setErros(locais)
      if (Object.keys(locais).length > 0) {
        focarPrimeiroErro(locais, CAMPOS)
        return
      }

      try {
        await criar({ ...dados, email: aparar(email) })
        // A senha não volta: a lista mostra só o aviso (RN15).
        const estado: EstadoListaUsuarios = { cadastrado: true }
        navigate('/usuarios', { replace: true, state: estado })
        return 'saiu-da-tela'
      } catch (erro) {
        if (erro instanceof ErroApi) {
          // 401: o cliente já encerrou a sessão e a RotaPrivada leva ao login.
          if (erro.tipo === 'sessao-encerrada') return
          if (erro.tipo === 'sem-permissao') {
            setSemPermissao(true)
            return
          }
          // Todo 409 aqui é e-mail em uso, inclusive "Conflito com dados existentes" (RN16).
          if (erro.tipo === 'conflito') {
            setErros({ email: EMAIL_JA_CADASTRADO })
            focarPrimeiroErro({ email: EMAIL_JA_CADASTRADO }, CAMPOS)
            return
          }
        }
        // Os dados digitados ficam no formulário (RN20); sem conexão, nada é reenviado sozinho.
        const { porCampo, topo } = separarErros(erro, CAMPOS)
        setErros(porCampo)
        setErroTopo(topo)
        focarPrimeiroErro(porCampo, CAMPOS)
      }
    })
  }

  if (semPermissao) return <SemPermissao />

  return (
    <main className="pagina">
      <p>
        <Link to="/usuarios">Voltar para usuários</Link>
      </p>
      <h1>Cadastrar funcionário</h1>
      <p className="texto-suave">
        O funcionário entra com este e-mail e a senha inicial que você definir. Ele não gerencia usuários.
      </p>

      {erroTopo && <Aviso tipo="erro">{erroTopo}</Aviso>}

      <form noValidate onSubmit={aoEnviar} aria-label="Cadastrar funcionário">
        <Campo
          id="nome"
          rotulo="Nome"
          autoComplete="off"
          autoCapitalize="words"
          valor={nome}
          aoMudar={(v) => {
            setNome(v)
            limparErro('nome')
          }}
          erro={erros.nome}
        />
        <Campo
          id="email"
          rotulo="E-mail do funcionário"
          type="email"
          inputMode="email"
          autoCapitalize="none"
          autoComplete="off"
          valor={email}
          aoMudar={(v) => {
            setEmail(v)
            limparErro('email')
          }}
          erro={erros.email}
        />
        <CampoSenha
          id="senha"
          rotulo="Senha inicial"
          // "off" (S12): o gerenciador de senhas do DONO não deve guardar a senha do funcionário como dele.
          autoComplete="off"
          dica="De 8 a 72 caracteres. Passe essa senha ao funcionário."
          valor={senha}
          aoMudar={(v) => {
            setSenha(v)
            limparErro('senha')
          }}
          erro={erros.senha}
        />
        <button type="submit" className="botao-principal" disabled={enviando}>
          {enviando ? 'Cadastrando...' : 'Cadastrar'}
        </button>
      </form>
    </main>
  )
}
