import { Link } from 'react-router-dom'
import { useAuth } from 'react-oidc-context'
import Logo from './Logo.jsx'

/**
 * Mise en page commune des espaces client, clinique et admin (maquettes « bleu et rouge », AMB-50) :
 * barre blanche avec bande rouge, logo, espace, onglets, nom de l'utilisateur et déconnexion,
 * puis la page en pleine largeur (1200 px max).
 *
 * onglets : [{ cle, libelle }] ; actif : la clé de l'onglet affiché ; onOnglet(cle) : changement d'onglet.
 */
export default function AppLayout({ espace, sousTitre, onglets = [], actif, onOnglet, children }) {
  const auth = useAuth()
  const profil = auth.user?.profile ?? {}
  const nom = [profil.given_name, profil.family_name].filter(Boolean).join(' ')

  return (
    <div className="app">
      <header className="app-barre">
        <div className="app-barre-contenu">
          <Link to="/espace" className="app-logo" aria-label="AmbuGo, accueil de mon espace"><Logo taille={34} /></Link>
          <span className="app-espace">{espace}</span>
          {onglets.length > 0 && (
            <nav className="app-onglets" aria-label="Navigation">
              {onglets.map((o) => (
                <button key={o.cle} type="button" className={actif === o.cle ? 'actif' : ''}
                        aria-current={actif === o.cle ? 'page' : undefined} onClick={() => onOnglet?.(o.cle)}>
                  {o.libelle}
                  {o.compteur > 0 && <span className="app-compteur">{o.compteur}</span>}
                </button>
              ))}
            </nav>
          )}
          <div className="app-utilisateur">
            <span>{sousTitre || nom}</span>
            <button type="button" className="app-deconnexion" onClick={() => auth.signoutRedirect()}>Se déconnecter</button>
          </div>
        </div>
      </header>
      <main className="app-main">{children}</main>
      <footer className="app-pied">
        <span><b>Urgence vitale ?</b> AmbuGo ne la traite pas : appelez le <b>141</b> (SAMU) ou le <b>15</b> (Protection civile).</span>
        <span>AmbuGo · Projet de fin d'année EMSI</span>
      </footer>
    </div>
  )
}

/** Titre de page des maquettes : grand titre + phrase d'explication. */
export function TitrePage({ titre, children, aDroite }) {
  return (
    <div className="app-titre">
      <div>
        <h1>{titre}</h1>
        {children && <p>{children}</p>}
      </div>
      {aDroite}
    </div>
  )
}
