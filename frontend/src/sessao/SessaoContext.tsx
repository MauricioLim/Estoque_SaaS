// Sessão do usuário: um único Context do React.
// O token vem do localStorage; nome, empresa e papel vêm só do /api/me (RN9).
import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { ErroApi, MENSAGENS, definirAoEncerrarSessao } from '../api/cliente'
import type { Me } from '../api/tipos'
import { buscarMe } from '../api/usuarios'
import { apagarToken, gravarToken, lerToken } from './armazenamento'

/**
 * - sem-sessao: não há token; a RotaPrivada leva ao login.
 * - carregando: há token e o /api/me ainda não respondeu.
 * - pronto: há token e me.
 * - sem-conexao / erro: o primeiro /api/me falhou sem encerrar a sessão (RN21, RN22).
 */
export type EstadoSessao = 'sem-sessao' | 'carregando' | 'pronto' | 'sem-conexao' | 'erro'

export interface Sessao {
  token: string | null
  me: Me | null
  estado: EstadoSessao
  /** Aviso para a tela de login, como "Sua sessão terminou. Entre novamente.". */
  aviso: string | null
  entrar: (token: string) => void
  sair: () => void
  /**
   * Consulta /api/me e atualiza `me`. Lança ErroApi em caso de falha, para a tela decidir.
   * Só muda `estado` para sem-conexao/erro quando ainda não havia `me` (carga inicial).
   */
  carregarMe: () => Promise<Me>
  limparAviso: () => void
}

const SessaoContext = createContext<Sessao | null>(null)

export function SessaoProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() => lerToken())
  const [me, setMe] = useState<Me | null>(null)
  const [estado, setEstado] = useState<EstadoSessao>(() => (lerToken() ? 'carregando' : 'sem-sessao'))
  const [aviso, setAviso] = useState<string | null>(null)
  const meRef = useRef<Me | null>(null)

  const zerar = useCallback(() => {
    meRef.current = null
    setToken(null)
    setMe(null)
    setEstado('sem-sessao')
  }, [])

  useEffect(() => {
    definirAoEncerrarSessao(() => {
      zerar()
      setAviso(MENSAGENS['sessao-encerrada'])
    })
    return () => definirAoEncerrarSessao(() => {})
  }, [zerar])

  const carregarMe = useCallback(async (): Promise<Me> => {
    const tokenDaChamada = lerToken()
    if (!meRef.current) setEstado('carregando')
    try {
      const dados = await buscarMe()
      // Se saiu ou trocou de conta durante a chamada, descarta a resposta (CA10).
      if (lerToken() !== tokenDaChamada) throw new ErroApi('sessao-encerrada')
      meRef.current = dados
      setMe(dados)
      setEstado('pronto')
      return dados
    } catch (e) {
      const erro = e instanceof ErroApi ? e : new ErroApi('inesperado')
      // sessao-encerrada já foi tratada por aoEncerrarSessao.
      if (erro.tipo !== 'sessao-encerrada' && !meRef.current && lerToken() === tokenDaChamada) {
        setEstado(erro.tipo === 'sem-conexao' ? 'sem-conexao' : 'erro')
      }
      throw erro
    }
  }, [])

  // Ao abrir, consulta /api/me se houver token (RN4).
  useEffect(() => {
    if (lerToken()) carregarMe().catch(() => {})
  }, [carregarMe])

  const entrar = useCallback(
    (novoToken: string) => {
      gravarToken(novoToken)
      meRef.current = null
      setMe(null)
      setToken(novoToken)
      setAviso(null)
      setEstado('carregando')
      carregarMe().catch(() => {})
    },
    [carregarMe],
  )

  const sair = useCallback(() => {
    apagarToken()
    zerar()
    setAviso(null)
  }, [zerar])

  const limparAviso = useCallback(() => setAviso(null), [])

  const valor = useMemo<Sessao>(
    () => ({ token, me, estado, aviso, entrar, sair, carregarMe, limparAviso }),
    [token, me, estado, aviso, entrar, sair, carregarMe, limparAviso],
  )

  return <SessaoContext.Provider value={valor}>{children}</SessaoContext.Provider>
}

export function useSessao(): Sessao {
  const sessao = useContext(SessaoContext)
  if (!sessao) throw new Error('useSessao precisa estar dentro de SessaoProvider')
  return sessao
}
