import type { ReactNode } from 'react'

interface Props {
  /** erro: role="alert" (lido na hora). info e sucesso: role="status". */
  tipo?: 'erro' | 'info' | 'sucesso'
  children: ReactNode
}

/** Mensagem no topo de um formulário ou tela. O conteúdo é texto puro. */
export default function Aviso({ tipo = 'info', children }: Props) {
  return (
    <div className={`aviso aviso-${tipo}`} role={tipo === 'erro' ? 'alert' : 'status'}>
      {children}
    </div>
  )
}
