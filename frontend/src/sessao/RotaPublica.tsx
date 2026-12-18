import { Navigate, Outlet } from 'react-router'
import { useSessao } from './SessaoContext'

/** Login e criar conta: quem já tem sessão vai para o início. */
export default function RotaPublica() {
  const { token } = useSessao()
  if (token) return <Navigate to="/" replace />
  return <Outlet />
}
