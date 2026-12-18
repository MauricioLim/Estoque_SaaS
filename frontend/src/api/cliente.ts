// Único ponto de acesso à API. Nenhuma tela chama fetch direto.
// Aqui ficam: endereço da API, token, tempo limite, tratamento do 401
// e a conversão de qualquer falha em ErroApi.
import { apagarToken, lerToken } from '../sessao/armazenamento'

export const TEMPO_LIMITE_MS = 20_000

const BASE_URL = ((import.meta.env.VITE_API_URL as string | undefined) || 'http://localhost:8080').replace(
  /\/+$/,
  '',
)

export type TipoErro =
  | 'sem-conexao'
  | 'sessao-encerrada'
  | 'credenciais'
  | 'sem-permissao'
  | 'validacao'
  | 'conflito'
  | 'nao-encontrado'
  | 'inesperado'

export const MENSAGENS: Record<TipoErro, string> = {
  'sem-conexao': 'Sem conexão. Verifique a internet e tente de novo.',
  'sessao-encerrada': 'Sua sessão terminou. Entre novamente.',
  credenciais: 'E-mail ou senha inválidos',
  'sem-permissao': 'Você não tem permissão para acessar esta tela',
  validacao: 'Confira os campos indicados.',
  conflito: 'Não foi possível concluir. Tente de novo.',
  'nao-encontrado': 'Não encontrado.',
  inesperado: 'Não foi possível concluir. Tente de novo.',
}

export class ErroApi extends Error {
  readonly tipo: TipoErro
  readonly status: number | null
  /** Só em `validacao`: mensagem por campo, como veio da API. */
  readonly campos: Record<string, string>
  /** Só em `validacao`: o `detail` da API (mensagem geral). */
  readonly geral: string | null

  constructor(
    tipo: TipoErro,
    opcoes: { mensagem?: string; status?: number | null; campos?: Record<string, string>; geral?: string | null } = {},
  ) {
    super(opcoes.mensagem || MENSAGENS[tipo])
    this.name = 'ErroApi'
    this.tipo = tipo
    this.status = opcoes.status ?? null
    this.campos = opcoes.campos ?? {}
    this.geral = opcoes.geral ?? null
  }
}

let aoEncerrarSessao: () => void = () => {}

/** O SessaoProvider registra aqui o que fazer quando a sessão termina. */
export function definirAoEncerrarSessao(callback: () => void): void {
  aoEncerrarSessao = callback
}

function encerrarSessao(): ErroApi {
  apagarToken()
  aoEncerrarSessao()
  return new ErroApi('sessao-encerrada')
}

export interface OpcoesApi {
  metodo?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  corpo?: unknown
  /** Padrão true. Login e criar conta passam false: não levam token. */
  autenticada?: boolean
}

interface ProblemDetail {
  detail?: unknown
  campos?: unknown
}

function textoOuNulo(valor: unknown): string | null {
  return typeof valor === 'string' && valor.trim() !== '' ? valor : null
}

function lerCampos(valor: unknown): Record<string, string> {
  const campos: Record<string, string> = {}
  if (valor && typeof valor === 'object' && !Array.isArray(valor)) {
    for (const [campo, mensagem] of Object.entries(valor)) {
      if (typeof mensagem === 'string') campos[campo] = mensagem
    }
  }
  return campos
}

/** Lê o corpo como JSON. Devolve undefined se vazio; lança se não for JSON. */
async function lerJson(resposta: Response): Promise<unknown> {
  const texto = await resposta.text()
  if (texto.trim() === '') return undefined
  return JSON.parse(texto)
}

export async function apiFetch<T>(caminho: string, opcoes: OpcoesApi = {}): Promise<T> {
  const { metodo = 'GET', corpo, autenticada = true } = opcoes

  const cabecalhos: Record<string, string> = { Accept: 'application/json' }
  let token: string | null = null
  if (autenticada) {
    token = lerToken()
    // Outra aba saiu: encerra aqui, sem chamar a API.
    if (!token) throw encerrarSessao()
    cabecalhos.Authorization = `Bearer ${token}`
  }
  if (corpo !== undefined) cabecalhos['Content-Type'] = 'application/json'

  let resposta: Response
  try {
    resposta = await fetch(`${BASE_URL}${caminho}`, {
      method: metodo,
      headers: cabecalhos,
      body: corpo !== undefined ? JSON.stringify(corpo) : undefined,
      signal: AbortSignal.timeout(TEMPO_LIMITE_MS),
    })
  } catch {
    // Tempo esgotado (TimeoutError), rede fora (TypeError) ou CORS recusado.
    // Não apaga o token (RN21).
    throw new ErroApi('sem-conexao')
  }

  const { status } = resposta

  if (status === 401) {
    // Com token: a sessão acabou, tenha o corpo vazio ou mensagem (CA17).
    // Sem token (login): é erro de credenciais, tratado pela própria tela.
    if (token) throw encerrarSessao()
    throw new ErroApi('credenciais', { status })
  }
  if (status === 502 || status === 503 || status === 504) {
    throw new ErroApi('sem-conexao', { status })
  }
  if (status === 403) throw new ErroApi('sem-permissao', { status })

  let dados: unknown
  try {
    dados = await lerJson(resposta)
  } catch {
    // Corpo que não é JSON (página HTML de proxy, por exemplo).
    throw new ErroApi('inesperado', { status })
  }

  if (resposta.ok) return dados as T

  const problema = (dados && typeof dados === 'object' ? dados : {}) as ProblemDetail
  const detail = textoOuNulo(problema.detail)

  switch (status) {
    case 400:
      throw new ErroApi('validacao', {
        status,
        mensagem: detail ?? undefined,
        campos: lerCampos(problema.campos),
        geral: detail ?? MENSAGENS.validacao,
      })
    case 404:
      throw new ErroApi('nao-encontrado', { status, mensagem: detail ?? undefined })
    case 409:
      throw new ErroApi('conflito', { status, mensagem: detail ?? undefined })
    default:
      throw new ErroApi('inesperado', { status })
  }
}
