// Guarda só a string do token no localStorage (decisão do plano, RN1).
// Nome, e-mail e papel ficam apenas em memória, vindos do /api/me.
export const CHAVE_TOKEN = 'validade.token'

// Plano B (bug B1): quando o navegador bloqueia o armazenamento do site (cookies e dados bloqueados,
// cota zerada em navegação privada), o token fica só nesta variável. A sessão funciona nesta aba
// e não sobrevive a recarregar ou fechar. Assim, quem acabou de criar a conta nunca fica preso.
let tokenEmMemoria: string | null = null

export function lerToken(): string | null {
  try {
    const token = localStorage.getItem(CHAVE_TOKEN)
    if (token) return token
  } catch {
    // Armazenamento bloqueado: usa o que estiver em memória.
  }
  return tokenEmMemoria
}

export function gravarToken(token: string): void {
  try {
    localStorage.setItem(CHAVE_TOKEN, token)
    tokenEmMemoria = null
  } catch {
    tokenEmMemoria = token
  }
}

export function apagarToken(): void {
  tokenEmMemoria = null
  try {
    localStorage.removeItem(CHAVE_TOKEN)
  } catch {
    // Sem armazenamento, não há o que apagar.
  }
}
