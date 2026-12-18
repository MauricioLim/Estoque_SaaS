// QA da Entrega 2: RN17 (o app confere antes de enviar as mesmas regras da API).
// Os casos de borda foram conferidos contra a API rodando (POST /api/auth/cadastro) em 2026-12-17.
import { describe, expect, it } from 'vitest'
import {
  aparar,
  validarCadastro,
  validarEmail,
  validarLogin,
  validarNome,
  validarNomeEmpresa,
  validarNovoUsuario,
  validarSenhaNova,
} from './validacao'

describe('validarNomeEmpresa e validarNome (até 150, contado antes de aparar)', () => {
  it('vazio ou só espaços/tab: "Informe ..."', () => {
    expect(validarNomeEmpresa('')).toBe('Informe o nome da empresa')
    expect(validarNomeEmpresa('   ')).toBe('Informe o nome da empresa')
    expect(validarNomeEmpresa('\t')).toBe('Informe o nome da empresa')
    expect(validarNome('')).toBe('Informe o nome')
  })

  it('150 caracteres passa; 151 não', () => {
    expect(validarNomeEmpresa('a'.repeat(150))).toBeNull()
    expect(validarNomeEmpresa('a'.repeat(151))).toBe('O nome da empresa deve ter até 150 caracteres')
    expect(validarNome('a'.repeat(151))).toBe('O nome deve ter até 150 caracteres')
  })

  it('conta os espaços das pontas, como a API (149 letras + 2 espaços = 151 recusa)', () => {
    expect(validarNomeEmpresa(' ' + 'a'.repeat(149) + ' ')).toBe('O nome da empresa deve ter até 150 caracteres')
  })

  it('emoji conta 2, como o String.length do Java (75 passam, 76 não)', () => {
    expect(validarNomeEmpresa('😀'.repeat(75))).toBeNull()
    expect(validarNomeEmpresa('😀'.repeat(76))).toBe('O nome da empresa deve ter até 150 caracteres')
  })

  it('só caractere invisível ou com caractere de controle: recusa', () => {
    expect(validarNomeEmpresa('\u200B')).toBe('O nome da empresa tem caracteres inválidos')
    expect(validarNomeEmpresa('Ana\u0007')).toBe('O nome da empresa tem caracteres inválidos')
    // A API responde "caracteres inválidos" para o NBSP; o front diz "Informe ...". O que importa: recusa.
    expect(validarNomeEmpresa('\u00A0')).not.toBeNull()
  })

  it('acentos, & e marcação são texto válido (quem escapa é a tela)', () => {
    expect(validarNomeEmpresa('Padaria Açaí & Pão')).toBeNull()
    expect(validarNome('<b>Ana</b><script>alert(1)</script>')).toBeNull()
  })
})

describe('validarEmail', () => {
  it('vazio ou só espaços: "Informe o e-mail"', () => {
    expect(validarEmail('')).toBe('Informe o e-mail')
    expect(validarEmail('   ')).toBe('Informe o e-mail')
  })

  it('apara as pontas antes de conferir', () => {
    expect(validarEmail('  DONO@EXEMPLO.TEST  ')).toBeNull()
    expect(aparar('\u200B dono@exemplo.test \uFEFF')).toBe('dono@exemplo.test')
  })

  it('sem @ ou com espaço no meio: "E-mail inválido"', () => {
    expect(validarEmail('x')).toBe('E-mail inválido')
    expect(validarEmail('a b@exemplo.test')).toBe('E-mail inválido')
    expect(validarEmail('a@@exemplo.test')).toBe('E-mail inválido')
  })

  it('254 passa; 255 não', () => {
    const local = 'a'.repeat(64)
    const base = `${local}@`
    const dominio254 = 'b'.repeat(254 - base.length)
    expect(validarEmail(base + dominio254)).toBeNull()
    expect(validarEmail(base + dominio254 + 'c')).toBe('O e-mail deve ter até 254 caracteres')
  })

  it('formato mais frouxo que o da API: a@b..c passa aqui e a API decide (CA37)', () => {
    expect(validarEmail('qa@b..c')).toBeNull()
  })
})

describe('validarSenhaNova (8 a 72 caracteres e até 72 bytes)', () => {
  it('vazia ou só espaços: "Informe a senha"', () => {
    expect(validarSenhaNova('')).toBe('Informe a senha')
    expect(validarSenhaNova('        ')).toBe('Informe a senha')
  })

  it('7 e 73 caracteres: mensagem de tamanho; 8 e 72 passam', () => {
    expect(validarSenhaNova('abc1234')).toBe('A senha deve ter de 8 a 72 caracteres')
    expect(validarSenhaNova('a'.repeat(73))).toBe('A senha deve ter de 8 a 72 caracteres')
    expect(validarSenhaNova('abcd1234')).toBeNull()
    expect(validarSenhaNova('a'.repeat(72))).toBeNull()
  })

  it('37 "ç" (74 bytes): mensagem de bytes, igual à da API; 36 "ç" (72 bytes) passa', () => {
    expect(validarSenhaNova('ç'.repeat(37))).toBe('A senha deve ter no máximo 72 bytes (letras acentuadas contam como 2)')
    expect(validarSenhaNova('ç'.repeat(36))).toBeNull()
  })
})

describe('validadores de formulário', () => {
  it('CA4: nome da empresa vazio e senha de 7 dão erro nos dois campos', () => {
    const erros = validarCadastro({ nomeEmpresa: '', nome: 'Ana', email: 'ana@exemplo.test', senha: 'abc1234' })
    expect(erros).toEqual({
      nomeEmpresa: 'Informe o nome da empresa',
      senha: 'A senha deve ter de 8 a 72 caracteres',
    })
  })

  it('CA8: login com e-mail vazio dá erro no e-mail; senha não é conferida por tamanho', () => {
    expect(validarLogin({ email: '  ', senha: 'x' })).toEqual({ email: 'Informe o e-mail' })
    expect(validarLogin({ email: 'a@exemplo.test', senha: '' })).toEqual({ senha: 'Informe a senha' })
  })

  it('novo funcionário: tudo vazio dá os três erros', () => {
    expect(validarNovoUsuario({ nome: '', email: '', senha: '' })).toEqual({
      nome: 'Informe o nome',
      email: 'Informe o e-mail',
      senha: 'Informe a senha',
    })
  })

  it('dados válidos: nenhum erro', () => {
    expect(
      validarCadastro({ nomeEmpresa: 'Mercadinho São João', nome: 'José', email: 'jose@exemplo.test', senha: 'senha1234' }),
    ).toEqual({})
  })
})
