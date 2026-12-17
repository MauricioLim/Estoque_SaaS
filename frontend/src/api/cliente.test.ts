import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { CHAVE_TOKEN } from '../sessao/armazenamento'
import { apiFetch, definirAoEncerrarSessao, ErroApi, TEMPO_LIMITE_MS } from './cliente'

function criarLocalStorage() {
  const dados = new Map<string, string>()
  return {
    getItem: (k: string) => dados.get(k) ?? null,
    setItem: (k: string, v: string) => void dados.set(k, String(v)),
    removeItem: (k: string) => void dados.delete(k),
    clear: () => dados.clear(),
  }
}

function resposta(status: number, corpo = '', tipo = 'application/json') {
  return new Response(status === 204 ? null : corpo, { status, headers: { 'Content-Type': tipo } })
}

function cabecalhos(chamada: number): Record<string, string> {
  return (fetchMock.mock.calls[chamada][1]?.headers ?? {}) as Record<string, string>
}

async function capturar(promessa: Promise<unknown>): Promise<ErroApi> {
  try {
    await promessa
  } catch (e) {
    expect(e).toBeInstanceOf(ErroApi)
    return e as ErroApi
  }
  throw new Error('era esperado um erro')
}

let fetchMock: ReturnType<typeof vi.fn<typeof fetch>>
let encerrou: ReturnType<typeof vi.fn<() => void>>
let armazenamento: ReturnType<typeof criarLocalStorage>

beforeEach(() => {
  armazenamento = criarLocalStorage()
  vi.stubGlobal('localStorage', armazenamento)
  fetchMock = vi.fn<typeof fetch>()
  vi.stubGlobal('fetch', fetchMock)
  encerrou = vi.fn<() => void>()
  definirAoEncerrarSessao(encerrou)
})

afterEach(() => {
  vi.unstubAllGlobals()
  definirAoEncerrarSessao(() => {})
})

describe('apiFetch: sessão', () => {
  it('anexa o token e usa o tempo limite de 20s', async () => {
    armazenamento.setItem(CHAVE_TOKEN, 'abc')
    fetchMock.mockResolvedValue(resposta(200, '{"ok":true}'))
    const timeout = vi.spyOn(AbortSignal, 'timeout')

    const dados = await apiFetch<{ ok: boolean }>('/api/me')

    expect(dados).toEqual({ ok: true })
    const [url] = fetchMock.mock.calls[0]
    expect(String(url).endsWith('/api/me')).toBe(true)
    expect(cabecalhos(0).Authorization).toBe('Bearer abc')
    expect(TEMPO_LIMITE_MS).toBe(20_000)
    expect(timeout).toHaveBeenCalledWith(20_000)
    timeout.mockRestore()
  })

  it('401 com corpo vazio, com token: apaga o token e encerra a sessão', async () => {
    armazenamento.setItem(CHAVE_TOKEN, 'abc')
    fetchMock.mockResolvedValue(resposta(401))

    const erro = await capturar(apiFetch('/api/usuarios'))

    expect(erro.tipo).toBe('sessao-encerrada')
    expect(armazenamento.getItem(CHAVE_TOKEN)).toBeNull()
    expect(encerrou).toHaveBeenCalledTimes(1)
  })

  it('401 com ProblemDetail, com token: apaga o token e encerra a sessão (CA17)', async () => {
    armazenamento.setItem(CHAVE_TOKEN, 'abc')
    fetchMock.mockResolvedValue(
      resposta(401, JSON.stringify({ status: 401, detail: 'Sessão inválida. Faça login novamente.' }), 'application/problem+json'),
    )

    const erro = await capturar(apiFetch('/api/me'))

    expect(erro.tipo).toBe('sessao-encerrada')
    expect(erro.message).toBe('Sua sessão terminou. Entre novamente.')
    expect(armazenamento.getItem(CHAVE_TOKEN)).toBeNull()
    expect(encerrou).toHaveBeenCalledTimes(1)
  })

  it('401 sem token (login): vira credenciais e não encerra a sessão', async () => {
    fetchMock.mockResolvedValue(resposta(401, JSON.stringify({ detail: 'E-mail ou senha inválidos' })))

    const erro = await capturar(apiFetch('/api/auth/login', { metodo: 'POST', corpo: {}, autenticada: false }))

    expect(erro.tipo).toBe('credenciais')
    expect(erro.message).toBe('E-mail ou senha inválidos')
    expect(encerrou).not.toHaveBeenCalled()
    expect(cabecalhos(0).Authorization).toBeUndefined()
  })

  it('chamada autenticada sem token guardado: encerra sem chamar a API', async () => {
    const erro = await capturar(apiFetch('/api/me'))

    expect(erro.tipo).toBe('sessao-encerrada')
    expect(fetchMock).not.toHaveBeenCalled()
    expect(encerrou).toHaveBeenCalledTimes(1)
  })
})

describe('apiFetch: sem conexão', () => {
  it('tempo esgotado vira sem-conexao e mantém o token', async () => {
    armazenamento.setItem(CHAVE_TOKEN, 'abc')
    fetchMock.mockRejectedValue(new DOMException('The operation timed out.', 'TimeoutError'))

    const erro = await capturar(apiFetch('/api/me'))

    expect(erro.tipo).toBe('sem-conexao')
    expect(erro.message).toBe('Sem conexão. Verifique a internet e tente de novo.')
    expect(armazenamento.getItem(CHAVE_TOKEN)).toBe('abc')
    expect(encerrou).not.toHaveBeenCalled()
  })

  it('TypeError de rede vira sem-conexao e mantém o token', async () => {
    armazenamento.setItem(CHAVE_TOKEN, 'abc')
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))

    const erro = await capturar(apiFetch('/api/me'))

    expect(erro.tipo).toBe('sem-conexao')
    expect(armazenamento.getItem(CHAVE_TOKEN)).toBe('abc')
    expect(encerrou).not.toHaveBeenCalled()
  })

  it.each([502, 503, 504])('%i vira sem-conexao e mantém o token', async (status) => {
    armazenamento.setItem(CHAVE_TOKEN, 'abc')
    fetchMock.mockResolvedValue(resposta(status, '<html>Bad Gateway</html>', 'text/html'))

    const erro = await capturar(apiFetch('/api/me'))

    expect(erro.tipo).toBe('sem-conexao')
    expect(armazenamento.getItem(CHAVE_TOKEN)).toBe('abc')
  })
})

describe('apiFetch: outros erros', () => {
  beforeEach(() => armazenamento.setItem(CHAVE_TOKEN, 'abc'))

  it('500 vira inesperado, sem detalhes técnicos', async () => {
    fetchMock.mockResolvedValue(resposta(500, JSON.stringify({ detail: 'NullPointerException' })))

    const erro = await capturar(apiFetch('/api/me'))

    expect(erro.tipo).toBe('inesperado')
    expect(erro.message).toBe('Não foi possível concluir. Tente de novo.')
    expect(armazenamento.getItem(CHAVE_TOKEN)).toBe('abc')
  })

  it('corpo HTML numa resposta 200 vira inesperado', async () => {
    fetchMock.mockResolvedValue(resposta(200, '<!doctype html><html></html>', 'text/html'))

    const erro = await capturar(apiFetch('/api/me'))

    expect(erro.tipo).toBe('inesperado')
  })

  it('403 vira sem-permissao e não encerra a sessão', async () => {
    fetchMock.mockResolvedValue(resposta(403))

    const erro = await capturar(apiFetch('/api/usuarios'))

    expect(erro.tipo).toBe('sem-permissao')
    expect(erro.message).toBe('Você não tem permissão para acessar esta tela')
    expect(armazenamento.getItem(CHAVE_TOKEN)).toBe('abc')
    expect(encerrou).not.toHaveBeenCalled()
  })

  it('409 vira conflito com a mensagem da API', async () => {
    fetchMock.mockResolvedValue(resposta(409, JSON.stringify({ status: 409, detail: 'E-mail já cadastrado' })))

    const erro = await capturar(apiFetch('/api/usuarios', { metodo: 'POST', corpo: { nome: 'Ana' } }))

    expect(erro.tipo).toBe('conflito')
    expect(erro.message).toBe('E-mail já cadastrado')
  })

  it('404 vira nao-encontrado com a mensagem da API', async () => {
    fetchMock.mockResolvedValue(resposta(404, JSON.stringify({ status: 404, detail: 'Usuário não encontrado' })))

    const erro = await capturar(apiFetch('/api/usuarios/99/desativar', { metodo: 'POST' }))

    expect(erro.tipo).toBe('nao-encontrado')
    expect(erro.message).toBe('Usuário não encontrado')
  })

  it('400 com campos vira validacao com campos e geral', async () => {
    fetchMock.mockResolvedValue(
      resposta(
        400,
        JSON.stringify({ title: 'Dados inválidos', status: 400, detail: 'Confira os campos indicados.', campos: { email: 'E-mail inválido' } }),
      ),
    )

    const erro = await capturar(apiFetch('/api/usuarios', { metodo: 'POST', corpo: {} }))

    expect(erro.tipo).toBe('validacao')
    expect(erro.campos).toEqual({ email: 'E-mail inválido' })
    expect(erro.geral).toBe('Confira os campos indicados.')
  })
})
