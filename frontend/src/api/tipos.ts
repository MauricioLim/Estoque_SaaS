// Tipos das respostas da API, conforme o contrato da entrega de gestão de usuários.

export type Papel = 'DONO' | 'FUNCIONARIO'

export interface TokenResponse {
  token: string
  tipo: string
  expiraEmSegundos: number
}

export interface UsuarioResponse {
  id: number
  nome: string
  email: string
  papel: Papel
  ativo: boolean
}

export interface EmpresaResumo {
  id: number
  nome: string
}

export interface Me {
  usuario: UsuarioResponse
  empresa: EmpresaResumo
}

export interface CadastroRequest {
  nomeEmpresa: string
  nome: string
  email: string
  senha: string
}

export interface LoginRequest {
  email: string
  senha: string
}

export interface NovoUsuarioRequest {
  nome: string
  email: string
  senha: string
}
