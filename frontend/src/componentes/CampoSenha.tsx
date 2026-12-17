import { useState } from 'react'
import Campo, { type CampoProps } from './Campo'

type Props = Omit<CampoProps, 'type' | 'sufixo' | 'inputMode' | 'autoCapitalize' | 'autoComplete'> & {
  /**
   * `current-password` no login; `new-password` no cadastro da própria conta;
   * `off` na senha inicial do funcionário, que não é do usuário logado (S12).
   */
  autoComplete: 'current-password' | 'new-password' | 'off'
}

/** Campo de senha com a opção de mostrar o texto (RN23). */
export default function CampoSenha(props: Props) {
  const [visivel, setVisivel] = useState(false)

  return (
    <Campo
      {...props}
      type={visivel ? 'text' : 'password'}
      autoCapitalize="none"
      sufixo={
        <button
          type="button"
          className="botao-secundario"
          aria-controls={props.id}
          aria-label={visivel ? 'Ocultar senha' : 'Mostrar senha'}
          onClick={() => setVisivel((v) => !v)}
        >
          {visivel ? 'Ocultar' : 'Mostrar'}
        </button>
      }
    />
  )
}
