import { useEffect } from 'react'
import { useAuth, hasAuthParams } from 'react-oidc-context'
import Logo from '../components/Logo.jsx'

/** Si l'utilisateur n'est pas connecté, on l'envoie sur la page de connexion Keycloak. */
export default function RouteProtegee({ children }) {
  const auth = useAuth()

  useEffect(() => {
    if (!auth.isLoading && !auth.isAuthenticated && !auth.activeNavigator && !hasAuthParams()) {
      auth.signinRedirect()
    }
  }, [auth.isLoading, auth.isAuthenticated, auth.activeNavigator])

  if (auth.error) {
    return (
      <div className="app-attente">
        <Logo taille={48} />
        <div className="erreur">Erreur de connexion : {auth.error.message}</div>
        <button onClick={() => auth.signinRedirect()}>Se reconnecter</button>
      </div>
    )
  }
  if (!auth.isAuthenticated) {
    return <div className="app-attente"><Logo taille={48} /><p>Chargement…</p></div>
  }
  return children
}
