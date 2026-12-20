import { useEffect, useState } from 'react'
import { Navigate } from 'react-router-dom'
import { useAuth } from 'react-oidc-context'
import api, { messageErreur } from '../api.js'
import { rolesDuToken } from '../auth/oidcConfig.js'
import AppLayout, { TitrePage } from '../components/AppLayout.jsx'
import Logo from '../components/Logo.jsx'
import Supervision from '../components/Supervision.jsx'
import ValidationComptes from '../components/ValidationComptes.jsx'
import DernieresReservations from '../components/DernieresReservations.jsx'
import { useChargement } from '../components/ux.jsx'

const ONGLETS_ADMIN = [
  { cle: 'supervision', libelle: 'Supervision' },
  { cle: 'comptes', libelle: 'Comptes à valider' },
]

/**
 * Point d'arrivée après la connexion : chaque rôle va sur son espace (maquettes AMB-50).
 * - client → « Demander un transport », ambulancier → /ambulancier, clinique → /clinique ;
 * - administrateur → supervision et comptes à valider, ici.
 */
export default function Espace() {
  const auth = useAuth()
  const roles = rolesDuToken(auth.user)
  const estAdmin = roles.includes('ADMIN')
  const [profil, setProfil] = useState(null)
  const [erreur, setErreur] = useState('')
  const [onglet, setOnglet] = useState('supervision')
  // nombre de comptes en attente, affiché sur l'onglet (rechargé toutes les 30 s)
  const [enAttente, , rechargerEnAttente] = useChargement('/users/admin/en-attente', 30000, estAdmin)

  useEffect(() => {
    if (!estAdmin) return
    api.get('/users/me')
      .then(({ data }) => setProfil(data))
      .catch((err) => setErreur(messageErreur(err)))
  }, [estAdmin])

  if (roles.includes('AMBULANCIER')) return <Navigate to="/ambulancier" replace />
  if (roles.includes('GESTIONNAIRE_CLINIQUE')) return <Navigate to="/clinique" replace />
  if (roles.includes('CLIENT')) return <Navigate to="/demander" replace />

  if (!estAdmin) {
    return (
      <div className="app-attente">
        <Logo taille={48} />
        <div className="erreur">Votre compte n'a pas encore de rôle. Contactez l'administrateur.</div>
        <button onClick={() => auth.signoutRedirect()}>Se déconnecter</button>
      </div>
    )
  }

  return (
    <AppLayout espace="Administrateur" onglets={ONGLETS_ADMIN.map((o) => (o.cle === 'comptes' ? { ...o, compteur: enAttente?.length ?? 0 } : o))} actif={onglet} onOnglet={setOnglet}
               sousTitre={profil ? `${profil.prenom} ${profil.nom}` : undefined}>
      {erreur && <div className="erreur">{erreur}</div>}
      {onglet === 'supervision' ? (
        <>
          <TitrePage titre="Supervision">Activité de la plateforme, mise à jour toutes les 30 secondes.</TitrePage>
          <Supervision />
          <DernieresReservations />
        </>
      ) : (
        <>
          <TitrePage titre="Comptes à valider">
            Les ambulanciers et les cliniques sont activés après vérification de leurs informations.
          </TitrePage>
          <ValidationComptes onChange={rechargerEnAttente} />
        </>
      )}
    </AppLayout>
  )
}
