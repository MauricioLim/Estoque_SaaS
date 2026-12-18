import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { criarConta } from '../api/auth'
import { ErroApi } from '../api/cliente'
import { separarErros } from '../api/erros'
import Aviso from '../componentes/Aviso'
import Campo from '../componentes/Campo'
import CampoSenha from '../componentes/CampoSenha'
import { useEnvioUnico } from '../componentes/useEnvioUnico'
import { useSessao } from '../sessao/SessaoContext'
import { aparar, focarPrimeiroErro, validarCadastro, type ErrosCampos } from '../validacao'

const CAMPOS = ['nomeEmpresa', 'nome', 'email', 'senha'] as const
const EMAIL_JA_CADASTRADO = 'E-mail já cadastrado'

export default function CriarConta() {
  const { entrar, limparAviso } = useSessao()
  const [nomeEmpresa, setNomeEmpresa] = useState('')
  const [nome, setNome] = useState('')
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erros, setErros] = useState<ErrosCampos>({})
  const [erroTopo, setErroTopo] = useState<string | null>(null)
  const { enviando, enviar } = useEnvioUnico()

  // O aviso de sessão encerrada é só da tela de login.
  useEffect(() => limparAviso(), [limparAviso])

  function limparErro(campo: string) {
    setErros(({ [campo]: _removido, ...resto }) => resto)
  }

  function aoEnviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    void enviar(async () => {
      setErroTopo(null)

      const dados = { nomeEmpresa, nome, email, senha }
      const locais = validarCadastro(dados)
      setErros(locais)
      if (Object.keys(locais).length > 0) {
        focarPrimeiroErro(locais, CAMPOS)
        return
      }

      try {
        const { token } = await criarConta({ ...dados, email: aparar(email) })
        entrar(token)
        return 'saiu-da-tela'
      } catch (erro) {
        // Todo 409 aqui é e-mail em uso, inclusive "Conflito com dados existentes" (RN16).
        if (erro instanceof ErroApi && erro.tipo === 'conflito') {
          setErros({ email: EMAIL_JA_CADASTRADO })
          focarPrimeiroErro({ email: EMAIL_JA_CADASTRADO }, CAMPOS)
          return
        }
        const { porCampo, topo } = separarErros(erro, CAMPOS)
        setErros(porCampo)
        setErroTopo(topo)
        focarPrimeiroErro(porCampo, CAMPOS)
      }
    })
  }

  return (
    <main className="pagina">
      <h1>Criar conta da empresa</h1>
      <p className="texto-suave">Você será o dono da conta e poderá dar acesso aos funcionários depois.</p>

      {erroTopo && <Aviso tipo="erro">{erroTopo}</Aviso>}

      <form noValidate onSubmit={aoEnviar} aria-label="Criar conta">
        <Campo
          id="nomeEmpresa"
          rotulo="Nome da empresa"
          autoComplete="organization"
          autoCapitalize="words"
          valor={nomeEmpresa}
          aoMudar={(v) => {
            setNomeEmpresa(v)
            limparErro('nomeEmpresa')
          }}
          erro={erros.nomeEmpresa}
        />
        <Campo
          id="nome"
          rotulo="Seu nome"
          autoComplete="name"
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
          rotulo="E-mail"
          type="email"
          inputMode="email"
          autoCapitalize="none"
          autoComplete="username"
          valor={email}
          aoMudar={(v) => {
            setEmail(v)
            limparErro('email')
          }}
          erro={erros.email}
          acaoDoErro={erros.email === EMAIL_JA_CADASTRADO ? <Link to="/login">Entrar</Link> : undefined}
        />
        <CampoSenha
          id="senha"
          rotulo="Senha"
          autoComplete="new-password"
          dica="De 8 a 72 caracteres."
          valor={senha}
          aoMudar={(v) => {
            setSenha(v)
            limparErro('senha')
          }}
          erro={erros.senha}
        />
        <button type="submit" className="botao-principal" disabled={enviando}>
          {enviando ? 'Criando conta...' : 'Criar conta'}
        </button>
      </form>

      <p className="rodape-formulario">
        Já tem conta? <Link to="/login">Entrar</Link>
      </p>
    </main>
  )
}
