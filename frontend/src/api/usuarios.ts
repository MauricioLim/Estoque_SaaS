import { apiFetch } from './cliente'
import type { Me, NovoUsuarioRequest, UsuarioResponse } from './tipos'

export function buscarMe(): Promise<Me> {
  return apiFetch<Me>('/api/me')
}

export function listar(): Promise<UsuarioResponse[]> {
  return apiFetch<UsuarioResponse[]>('/api/usuarios')
}

export function criar(dados: NovoUsuarioRequest): Promise<UsuarioResponse> {
  return apiFetch<UsuarioResponse>('/api/usuarios', { metodo: 'POST', corpo: dados })
}

export function desativar(id: number): Promise<UsuarioResponse> {
  return apiFetch<UsuarioResponse>(`/api/usuarios/${encodeURIComponent(id)}/desativar`, { metodo: 'POST' })
}

export function reativar(id: number): Promise<UsuarioResponse> {
  return apiFetch<UsuarioResponse>(`/api/usuarios/${encodeURIComponent(id)}/reativar`, { metodo: 'POST' })
}
