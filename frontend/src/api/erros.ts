import { ErroApi, MENSAGENS } from './cliente'

export interface ErrosSeparados {
  /** Mensagens dos campos que existem no formulário, para aparecer ao lado de cada um. */
  porCampo: Record<string, string>
  /** Mensagem para o topo do formulário, ou null se não houver. */
  topo: string | null
}

/**
 * Separa um erro da API entre os campos do formulário e o topo.
 * - 400 com `campos`: os do formulário vão para porCampo; os de fora, para o topo.
 * - 400 sem `campos`: o `detail` vai para o topo.
 * - Outros erros: a mensagem do ErroApi vai para o topo.
 */
export function separarErros(erro: unknown, camposDoFormulario: readonly string[]): ErrosSeparados {
  if (!(erro instanceof ErroApi)) {
    return { porCampo: {}, topo: MENSAGENS.inesperado }
  }
  if (erro.tipo !== 'validacao') {
    return { porCampo: {}, topo: erro.message }
  }

  const porCampo: Record<string, string> = {}
  const deFora: string[] = []
  for (const [campo, mensagem] of Object.entries(erro.campos)) {
    if (camposDoFormulario.includes(campo)) porCampo[campo] = mensagem
    else deFora.push(mensagem)
  }

  if (deFora.length > 0) return { porCampo, topo: deFora.join('. ') }
  if (Object.keys(porCampo).length === 0) return { porCampo, topo: erro.geral ?? erro.message }
  return { porCampo, topo: null }
}
