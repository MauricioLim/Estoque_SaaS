// QA da Entrega 2: armazenamento do token (RN1) e navegador com armazenamento bloqueado (bug B1 do qa.md).
import { afterEach, describe, expect, it, vi } from 'vitest'
import { CHAVE_TOKEN, apagarToken, gravarToken, lerToken } from './armazenamento'

function storageEmMemoria(): Storage {
  const dados = new Map<string, string>()
  return {
    get length() {
      return dados.size
    },
    clear: () => dados.clear(),
    getItem: (k: string) => dados.get(k) ?? null,
    key: (i: number) => [...dados.keys()][i] ?? null,
    removeItem: (k: string) => void dados.delete(k),
    setItem: (k: string, v: string) => void dados.set(k, String(v)),
  }
}

function storageBloqueado(): Storage {
  const bloqueado = () => {
    throw new DOMException('O acesso ao armazenamento foi negado', 'SecurityError')
  }
  return { length: 0, clear: bloqueado, getItem: bloqueado, key: bloqueado, removeItem: bloqueado, setItem: bloqueado }
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('armazenamento do token', () => {
  it('grava só a string do token na chave validade.token, lê e apaga', () => {
    const storage = storageEmMemoria()
    vi.stubGlobal('localStorage', storage)

    gravarToken('abc.def.ghi')
    expect(storage.length).toBe(1)
    expect(storage.getItem(CHAVE_TOKEN)).toBe('abc.def.ghi')
    expect(lerToken()).toBe('abc.def.ghi')

    apagarToken()
    expect(lerToken()).toBeNull()
  })

  it('token vazio guardado conta como sem sessão', () => {
    const storage = storageEmMemoria()
    storage.setItem(CHAVE_TOKEN, '')
    vi.stubGlobal('localStorage', storage)
    expect(lerToken()).toBeNull()
  })

  it('armazenamento bloqueado: ler e apagar não lançam', () => {
    vi.stubGlobal('localStorage', storageBloqueado())
    expect(lerToken()).toBeNull()
    expect(() => apagarToken()).not.toThrow()
  })

  // BUG B1 (qa.md): antes, gravarToken lançava a DOMException; o login e a criação de conta mostravam o
  // erro genérico (a conta era criada e o segundo envio dava "E-mail já cadastrado"). Correção escolhida:
  // com o armazenamento bloqueado, o token fica em memória. A sessão funciona nesta aba e não sobrevive
  // a recarregar ou fechar; assim não há mensagem de erro a mostrar, e quem criou a conta entra direto.
  it('BUG B1: armazenamento bloqueado: gravar não lança e a sessão segue em memória', () => {
    vi.stubGlobal('localStorage', storageBloqueado())
    expect(() => gravarToken('abc.def.ghi')).not.toThrow()
    expect(lerToken()).toBe('abc.def.ghi')

    apagarToken()
    expect(lerToken()).toBeNull()
  })

  it('BUG B1: escrita recusada (cota zerada) com leitura funcionando ainda deixa ler o token', () => {
    const storage = storageEmMemoria()
    storage.setItem = () => {
      throw new DOMException('Cota excedida', 'QuotaExceededError')
    }
    vi.stubGlobal('localStorage', storage)

    gravarToken('abc.def.ghi')
    expect(lerToken()).toBe('abc.def.ghi')

    apagarToken()
    expect(lerToken()).toBeNull()
  })

  it('com o armazenamento funcionando, o token não fica guardado em memória', () => {
    const storage = storageEmMemoria()
    vi.stubGlobal('localStorage', storage)

    gravarToken('abc.def.ghi')
    // Como se outra aba tivesse saído: esta aba também passa a estar sem sessão.
    storage.removeItem(CHAVE_TOKEN)
    expect(lerToken()).toBeNull()
  })
})
