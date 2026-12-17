import { renderToStaticMarkup } from 'react-dom/server'
import { describe, expect, it } from 'vitest'
import Campo from './Campo'

const semAcao = () => {}

describe('Campo', () => {
  it('mostra o erro ligado ao campo por aria-describedby e marca aria-invalid', () => {
    const html = renderToStaticMarkup(
      <Campo id="email" rotulo="E-mail" valor="x" aoMudar={semAcao} erro="E-mail inválido" />,
    )

    expect(html).toContain('<label for="email">E-mail</label>')
    expect(html).toMatch(/<input[^>]*id="email"[^>]*aria-invalid="true"/)
    expect(html).toMatch(/<input[^>]*aria-describedby="email-erro"/)
    expect(html).toContain('<p id="email-erro" class="campo-erro">E-mail inválido</p>')
  })

  it('sem erro: não marca aria-invalid nem aponta para mensagem que não existe', () => {
    const html = renderToStaticMarkup(<Campo id="nome" rotulo="Nome" valor="Ana" aoMudar={semAcao} />)

    expect(html).not.toContain('aria-invalid')
    expect(html).not.toContain('aria-describedby')
    expect(html).not.toContain('nome-erro')
  })

  it('com dica e erro: aria-describedby aponta para os dois', () => {
    const html = renderToStaticMarkup(
      <Campo id="senha" rotulo="Senha" valor="" aoMudar={semAcao} dica="De 8 a 72 caracteres." erro="Informe a senha" />,
    )

    expect(html).toContain('aria-describedby="senha-dica senha-erro"')
    expect(html).toContain('id="senha-dica"')
    expect(html).toContain('id="senha-erro"')
  })

  it('escapa marcação vinda do usuário no valor, no rótulo e no erro (RN24, CA22)', () => {
    const perigoso = '<b>Ana</b><script>alert(1)</script>'
    const html = renderToStaticMarkup(
      <Campo id="nome" rotulo={perigoso} valor={perigoso} aoMudar={semAcao} erro={perigoso} />,
    )

    expect(html).not.toContain('<b>')
    expect(html).not.toContain('<script')
    expect(html).toContain('&lt;b&gt;Ana&lt;/b&gt;&lt;script&gt;alert(1)&lt;/script&gt;')
  })
})
