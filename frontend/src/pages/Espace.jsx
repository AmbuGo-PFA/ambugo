import { useEffect, useState } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { useAuth } from 'react-oidc-context'
import api, { messageErreur } from '../api.js'
import { rolesDuToken } from '../auth/oidcConfig.js'
import ValidationComptes from '../components/ValidationComptes.jsx'
import Supervision from '../components/Supervision.jsx'

const LIBELLES = {
  CLIENT: 'Client',
  AMBULANCIER: 'Ambulancier',
  GESTIONNAIRE_CLINIQUE: 'Gestionnaire de clinique',
  ADMIN: 'Administrateur',
}

// Page temporaire : chaque rôle aura ensuite son propre tableau de bord
export default function Espace() {
  const auth = useAuth()
  const [profil, setProfil] = useState(null)
  const [erreur, setErreur] = useState('')
  const roles = rolesDuToken(auth.user)
  const estAmbulancier = roles.includes('AMBULANCIER')
  const estGestionnaire = roles.includes('GESTIONNAIRE_CLINIQUE')

  useEffect(() => {
    if (estAmbulancier || estGestionnaire) return
    api.get('/users/me')
      .then(({ data }) => setProfil(data))
      .catch((err) => setErreur(messageErreur(err)))
  }, [estAmbulancier, estGestionnaire])

  // L'ambulancier a son propre espace (écrans mobiles des maquettes)
  if (estAmbulancier) return <Navigate to="/ambulancier" replace />
  // Le gestionnaire de clinique a son tableau de bord (AMB-38)
  if (estGestionnaire) return <Navigate to="/clinique" replace />

  return (
    <div className="page-centre">
      <div className={`carte ${profil?.role === 'ADMIN' ? 'tres-large' : 'large'}`}>
        <div className="entete">
          <h1 className="logo">AmbuGo</h1>
          <button className="petit" onClick={() => auth.signoutRedirect()}>Se déconnecter</button>
        </div>

        {erreur && <div className="erreur">{erreur}</div>}
        {!profil && !erreur && <p className="sous-titre">Chargement du profil…</p>}

        {profil && (
          <>
            <p>Bonjour <b>{profil.prenom} {profil.nom}</b></p>
            <p className="sous-titre">{LIBELLES[profil.role]} · {profil.email}</p>
            {profil.role === 'CLIENT' && (
              <Link className="bouton-secondaire" to="/demander">Demander un ambulancier</Link>
            )}
            {profil.role === 'ADMIN' && <Supervision />}
            {profil.role === 'ADMIN' && <ValidationComptes />}
          </>
        )}
      </div>
    </div>
  )
}
