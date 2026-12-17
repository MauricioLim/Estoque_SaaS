// QA (reteste da rodada 1): regressão do bug B3. A tela de erro da lista de usuários precisa ter saídas
// além de "Tentar de novo": "Sair" e "Voltar para o início".
import { renderToStaticMarkup } from 'react-dom/server'
import { MemoryRouter } from 'react-router'
import { describe, expect, it } from 'vitest'
import SemConexao from './SemConexao'

const semAcao = () => {}

function render(el: React.ReactElement): string {
  return renderToStaticMarkup(<MemoryRouter>{el}</MemoryRouter>)
}

describe('SemConexao', () => {
  it('B3: com aoSair e linkInicio mostra Tentar de novo, Sair e Voltar para o início', () => {
    const html = render(<SemConexao aoTentarDeNovo={semAcao} aoSair={semAcao} linkInicio />)

    expect(html).toContain('role="alert"')
    expect(html).toContain('Sem conexão')
    expect(html).toMatch(/<button[^>]*>Tentar de novo<\/button>/)
    expect(html).toMatch(/<button[^>]*>Sair<\/button>/)
    expect(html).toMatch(/<a[^>]*href="\/"[^>]*>Voltar para o início<\/a>/)
  })

  it('mensagem própria substitui a de sem conexão', () => {
    const html = render(
      <SemConexao aoTentarDeNovo={semAcao} mensagem="Não foi possível concluir. Tente de novo." aoSair={semAcao} linkInicio />,
    )
    expect(html).toContain('Não foi possível concluir. Tente de novo.')
    expect(html).not.toContain('Sem conexão')
  })

  it('sem as opções (RotaPrivada sem aoSair): não inventa saídas', () => {
    const html = render(<SemConexao aoTentarDeNovo={semAcao} />)
    expect(html).toContain('Tentar de novo')
    expect(html).not.toContain('>Sair<')
    expect(html).not.toContain('Voltar para o início')
  })
})
