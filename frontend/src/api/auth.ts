// Login e criar conta não levam token: um 401 aqui é "E-mail ou senha inválidos".
import { apiFetch } from './cliente'
import type { CadastroRequest, LoginRequest, TokenResponse } from './tipos'

export function entrar(dados: LoginRequest): Promise<TokenResponse> {
  return apiFetch<TokenResponse>('/api/auth/login', { metodo: 'POST', corpo: dados, autenticada: false })
}

export function criarConta(dados: CadastroRequest): Promise<TokenResponse> {
  return apiFetch<TokenResponse>('/api/auth/cadastro', { metodo: 'POST', corpo: dados, autenticada: false })
}
