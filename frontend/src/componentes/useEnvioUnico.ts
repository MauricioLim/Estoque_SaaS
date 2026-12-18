import { useCallback, useRef, useState } from 'react'

/**
 * A ação devolve 'saiu-da-tela' quando o sucesso leva para outra tela (login, criar conta):
 * a trava continua, e nada de segundo envio entre a resposta e a troca de tela.
 * Em qualquer outro caso (erro tratado pela tela, ou sucesso que fica na tela), a trava é liberada.
 */
export type ResultadoEnvio = void | 'saiu-da-tela'

/**
 * Envio único (RN19). O `useRef` bloqueia o segundo toque na hora, antes de a tela
 * ser redesenhada com o botão desabilitado; `enviando` serve para a tela.
 */
export function useEnvioUnico() {
  const trava = useRef(false)
  const [enviando, setEnviando] = useState(false)

  const enviar = useCallback(async (acao: () => Promise<ResultadoEnvio>): Promise<void> => {
    if (trava.current) return
    trava.current = true
    setEnviando(true)
    let resultado: ResultadoEnvio = undefined
    try {
      resultado = await acao()
    } finally {
      if (resultado !== 'saiu-da-tela') {
        trava.current = false
        setEnviando(false)
      }
    }
  }, [])

  return { enviando, enviar }
}
