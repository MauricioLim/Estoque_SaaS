// Validação local dos formulários, com as MESMAS mensagens da API (tabela do contrato).
// A API continua sendo quem decide (RN17): isto só evita uma ida à API à toa.
// A ordem das checagens segue a prioridade da API: vazio, tamanho, formato, demais.

export type ErrosCampos = Record<string, string>

// Espaços Unicode (inclui U+00A0) e caracteres de formato invisíveis (U+200B, U+FEFF),
// como o Texto.invisivel do backend.
const INVISIVEL_PONTAS = /^[\s\p{Z}\p{Cf}]+|[\s\p{Z}\p{Cf}]+$/gu
const SO_INVISIVEIS = /^[\s\p{Z}\p{Cf}]*$/u
const CONTROLE = /\p{Cc}/u
const FORMATO_EMAIL = /^[^\s@]+@[^\s@]+$/

const LIMITE_NOME = 150
const LIMITE_EMAIL = 254
const SENHA_MIN = 8
const SENHA_MAX = 72
const SENHA_MAX_BYTES = 72

/** Remove espaços e caracteres invisíveis das pontas (o backend faz o mesmo com o e-mail). */
export function aparar(valor: string): string {
  return valor.replace(INVISIVEL_PONTAS, '')
}

function vazio(valor: string): boolean {
  return valor.trim() === ''
}

interface MensagensTexto {
  vazio: string
  tamanho: string
  invalido: string
}

/** Nome conta `length` ANTES de aparar, como a API. */
function validarTexto(valor: string, m: MensagensTexto): string | null {
  if (vazio(valor)) return m.vazio
  if (valor.length > LIMITE_NOME) return m.tamanho
  if (CONTROLE.test(valor) || SO_INVISIVEIS.test(valor)) return m.invalido
  return null
}

export function validarNomeEmpresa(valor: string): string | null {
  return validarTexto(valor, {
    vazio: 'Informe o nome da empresa',
    tamanho: 'O nome da empresa deve ter até 150 caracteres',
    invalido: 'O nome da empresa tem caracteres inválidos',
  })
}

export function validarNome(valor: string): string | null {
  return validarTexto(valor, {
    vazio: 'Informe o nome',
    tamanho: 'O nome deve ter até 150 caracteres',
    invalido: 'O nome tem caracteres inválidos',
  })
}

export function validarEmail(valor: string): string | null {
  const email = aparar(valor)
  if (email === '') return 'Informe o e-mail'
  if (email.length > LIMITE_EMAIL) return 'O e-mail deve ter até 254 caracteres'
  if (!FORMATO_EMAIL.test(email)) return 'E-mail inválido'
  return null
}

export function validarSenhaNova(valor: string): string | null {
  if (vazio(valor)) return 'Informe a senha'
  if (valor.length < SENHA_MIN || valor.length > SENHA_MAX) return 'A senha deve ter de 8 a 72 caracteres'
  if (new TextEncoder().encode(valor).length > SENHA_MAX_BYTES) {
    return 'A senha deve ter no máximo 72 bytes (letras acentuadas contam como 2)'
  }
  return null
}

/** Junta só os campos com erro. */
function juntar(erros: Record<string, string | null>): ErrosCampos {
  const resultado: ErrosCampos = {}
  for (const [campo, mensagem] of Object.entries(erros)) {
    if (mensagem) resultado[campo] = mensagem
  }
  return resultado
}

export function validarLogin(dados: { email: string; senha: string }): ErrosCampos {
  return juntar({
    email: aparar(dados.email) === '' ? 'Informe o e-mail' : null,
    senha: vazio(dados.senha) ? 'Informe a senha' : null,
  })
}

export function validarCadastro(dados: { nomeEmpresa: string; nome: string; email: string; senha: string }): ErrosCampos {
  return juntar({
    nomeEmpresa: validarNomeEmpresa(dados.nomeEmpresa),
    nome: validarNome(dados.nome),
    email: validarEmail(dados.email),
    senha: validarSenhaNova(dados.senha),
  })
}

/** Leva o foco ao primeiro campo com erro, na ordem do formulário (teclado e leitor de tela). */
export function focarPrimeiroErro(erros: ErrosCampos, ordem: readonly string[]): void {
  const primeiro = ordem.find((campo) => erros[campo])
  if (primeiro) document.getElementById(primeiro)?.focus()
}

/** Usado pelo cadastro de funcionário (T6): mesmas regras de nome, e-mail e senha. */
export function validarNovoUsuario(dados: { nome: string; email: string; senha: string }): ErrosCampos {
  return juntar({
    nome: validarNome(dados.nome),
    email: validarEmail(dados.email),
    senha: validarSenhaNova(dados.senha),
  })
}
