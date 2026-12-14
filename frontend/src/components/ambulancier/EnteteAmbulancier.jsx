import { useAuth } from 'react-oidc-context'
import Logo from '../Logo.jsx'
import { TYPES } from '../MesDemandes.jsx'

/**
 * En-tête des écrans ambulancier (maquette AmbAccueil), en bleu nuit avec la bande rouge (AMB-50).
 * Pas de société : la ligne du dessous montre l'immatriculation et le type de l'ambulance.
 */
export default function EnteteAmbulancier({ ambulance }) {
  const auth = useAuth()
  const prenom = auth.user?.profile?.given_name || ''

  return (
    <header className="entete-ecran sombre">
      <div>
        <Logo taille={26} clair />
        <h1>Bonjour {prenom}</h1>
        <div className="sous-titre-ecran">
          {ambulance ? `${ambulance.immatriculation} · ${TYPES[ambulance.type]}` : 'Ambulancier'}
        </div>
      </div>
      <button className="lien-entete" onClick={() => auth.signoutRedirect()}>Se déconnecter</button>
    </header>
  )
}
