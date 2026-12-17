// Guarda só a string do token no localStorage (decisão do plano, RN1).
// Nome, e-mail e papel ficam apenas em memória, vindos do /api/me.
export const CHAVE_TOKEN = 'validade.token'

export function lerToken(): string | null {
  try {
    const token = localStorage.getItem(CHAVE_TOKEN)
    return token ? token : null
  } catch {
    // Navegador com armazenamento bloqueado: trata como sem sessão.
    return null
  }
}

export function gravarToken(token: string): void {
  localStorage.setItem(CHAVE_TOKEN, token)
}

export function apagarToken(): void {
  try {
    localStorage.removeItem(CHAVE_TOKEN)
  } catch {
    // Sem armazenamento, não há o que apagar.
  }
}
