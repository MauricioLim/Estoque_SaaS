import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { entrar as entrarNaApi } from '../api/auth'
import { separarErros } from '../api/erros'
import Aviso from '../componentes/Aviso'
import Campo from '../componentes/Campo'
import CampoSenha from '../componentes/CampoSenha'
import { useEnvioUnico } from '../componentes/useEnvioUnico'
import { useSessao } from '../sessao/SessaoContext'
import { aparar, focarPrimeiroErro, validarLogin, type ErrosCampos } from '../validacao'

const CAMPOS = ['email', 'senha'] as const

export default function Login() {
  const { aviso, entrar, limparAviso } = useSessao()
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erros, setErros] = useState<ErrosCampos>({})
  const [erroTopo, setErroTopo] = useState<string | null>(null)
  const { enviando, enviar } = useEnvioUnico()

  function limparErro(campo: string) {
    setErros(({ [campo]: _removido, ...resto }) => resto)
  }

  function aoEnviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    void enviar(async () => {
      limparAviso()
      setErroTopo(null)

      const locais = validarLogin({ email, senha })
      setErros(locais)
      if (Object.keys(locais).length > 0) {
        focarPrimeiroErro(locais, CAMPOS)
        return
      }

      try {
        const { token } = await entrarNaApi({ email: aparar(email), senha })
        // Com o token, a RotaPublica leva sempre para a tela inicial (RN7).
        entrar(token)
        return 'saiu-da-tela'
      } catch (erro) {
        // 401 aqui é "E-mail ou senha inválidos" (credenciais), no topo. Os dados ficam (RN20).
        const { porCampo, topo } = separarErros(erro, CAMPOS)
        setErros(porCampo)
        setErroTopo(topo)
        focarPrimeiroErro(porCampo, CAMPOS)
      }
    })
  }

  return (
    <main className="pagina">
      <h1>Entrar</h1>

      {aviso && <Aviso tipo="info">{aviso}</Aviso>}
      {erroTopo && <Aviso tipo="erro">{erroTopo}</Aviso>}

      <form noValidate onSubmit={aoEnviar} aria-label="Entrar">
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
        />
        <CampoSenha
          id="senha"
          rotulo="Senha"
          autoComplete="current-password"
          valor={senha}
          aoMudar={(v) => {
            setSenha(v)
            limparErro('senha')
          }}
          erro={erros.senha}
        />
        <button type="submit" className="botao-principal" disabled={enviando}>
          {enviando ? 'Entrando...' : 'Entrar'}
        </button>
      </form>

      <p className="rodape-formulario">
        Ainda não tem conta? <Link to="/criar-conta">Criar conta da empresa</Link>
      </p>
    </main>
  )
}
