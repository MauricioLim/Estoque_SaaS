import { describe, expect, it } from 'vitest'
import { ErroApi } from './cliente'
import { separarErros } from './erros'

describe('separarErros', () => {
  it('400 com campos: separa os do formulário dos de fora', () => {
    const erro = new ErroApi('validacao', {
      status: 400,
      mensagem: 'Confira os campos indicados.',
      geral: 'Confira os campos indicados.',
      campos: { email: 'E-mail inválido', senha: 'A senha deve ter de 8 a 72 caracteres', papel: 'Papel inválido' },
    })

    const { porCampo, topo } = separarErros(erro, ['nome', 'email', 'senha'])

    expect(porCampo).toEqual({ email: 'E-mail inválido', senha: 'A senha deve ter de 8 a 72 caracteres' })
    expect(topo).toBe('Papel inválido')
  })

  it('400 com campos, todos no formulário: nada no topo', () => {
    const erro = new ErroApi('validacao', { geral: 'Confira os campos indicados.', campos: { email: 'E-mail inválido' } })

    expect(separarErros(erro, ['email'])).toEqual({ porCampo: { email: 'E-mail inválido' }, topo: null })
  })

  it('400 sem campos: o detail vai para o topo', () => {
    const erro = new ErroApi('validacao', {
      status: 400,
      mensagem: 'Não foi possível ler os dados enviados.',
      geral: 'Não foi possível ler os dados enviados.',
    })

    expect(separarErros(erro, ['email', 'senha'])).toEqual({
      porCampo: {},
      topo: 'Não foi possível ler os dados enviados.',
    })
  })

  it('outros ErroApi: a mensagem vai para o topo', () => {
    const erro = new ErroApi('conflito', { status: 409, mensagem: 'E-mail já cadastrado' })

    expect(separarErros(erro, ['email'])).toEqual({ porCampo: {}, topo: 'E-mail já cadastrado' })
  })

  it('erro que não é ErroApi: mensagem genérica, sem detalhes técnicos', () => {
    expect(separarErros(new Error('stack trace'), ['email'])).toEqual({
      porCampo: {},
      topo: 'Não foi possível concluir. Tente de novo.',
    })
  })
})
