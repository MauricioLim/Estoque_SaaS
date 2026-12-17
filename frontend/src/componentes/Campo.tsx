import type { HTMLInputAutoCompleteAttribute, HTMLInputTypeAttribute, ReactNode } from 'react'

export interface CampoProps {
  /** id do input; o erro usa `${id}-erro` e a dica `${id}-dica`. */
  id: string
  rotulo: string
  valor: string
  aoMudar: (valor: string) => void
  /** Mensagem de erro ao lado do campo. Texto puro: sempre escapado. */
  erro?: string | null
  /** Algo junto do erro, como o link "Entrar" no e-mail já cadastrado. */
  acaoDoErro?: ReactNode
  dica?: string
  type?: HTMLInputTypeAttribute
  inputMode?: 'email' | 'text' | 'numeric' | 'tel' | 'search' | 'url' | 'decimal' | 'none'
  autoComplete?: HTMLInputAutoCompleteAttribute
  autoCapitalize?: 'none' | 'off' | 'on' | 'sentences' | 'words' | 'characters'
  /** Elemento ao lado do input, como o botão Mostrar da senha. */
  sufixo?: ReactNode
  desabilitado?: boolean
}

export default function Campo({
  id,
  rotulo,
  valor,
  aoMudar,
  erro,
  acaoDoErro,
  dica,
  type = 'text',
  inputMode,
  autoComplete,
  autoCapitalize,
  sufixo,
  desabilitado,
}: CampoProps) {
  const idErro = `${id}-erro`
  const idDica = `${id}-dica`
  const descritores = [dica ? idDica : null, erro ? idErro : null].filter(Boolean).join(' ')

  const input = (
    <input
      id={id}
      name={id}
      type={type}
      value={valor}
      onChange={(e) => aoMudar(e.target.value)}
      inputMode={inputMode}
      autoComplete={autoComplete}
      autoCapitalize={autoCapitalize}
      autoCorrect={autoCapitalize === 'none' ? 'off' : undefined}
      spellCheck={autoCapitalize === 'none' ? false : undefined}
      aria-invalid={erro ? true : undefined}
      aria-describedby={descritores || undefined}
      disabled={desabilitado}
    />
  )

  return (
    <div className="campo">
      <label htmlFor={id}>{rotulo}</label>
      {sufixo ? (
        <div className="campo-linha">
          {input}
          {sufixo}
        </div>
      ) : (
        input
      )}
      {dica && (
        <p id={idDica} className="campo-dica">
          {dica}
        </p>
      )}
      {erro && (
        <p id={idErro} className="campo-erro">
          {erro}
          {acaoDoErro && <> {acaoDoErro}</>}
        </p>
      )}
    </div>
  )
}
