import { useEffect, useState } from 'react'
import { useAuth } from 'react-oidc-context'
import api, { messageErreur } from '../../api.js'
import { rolesDuToken } from '../../auth/oidcConfig.js'
import FicheClinique from '../../components/clinique/FicheClinique.jsx'
import LitsSpecialites from '../../components/clinique/LitsSpecialites.jsx'

const ONGLETS = {
  admissions: 'Admissions',
  lits: 'Lits et spécialités',
  fiche: 'Ma clinique',
}

/**
 * Tableau de bord du gestionnaire de clinique (AMB-38).
 * Sans fiche (GET /cliniques/ma-clinique → 404), on affiche d'abord le formulaire de création.
 */
export default function EspaceClinique() {
  const auth = useAuth()
  const estGestionnaire = rolesDuToken(auth.user).includes('GESTIONNAIRE_CLINIQUE')
  // undefined = chargement, null = pas encore de fiche
  const [clinique, setClinique] = useState(undefined)
  const [onglet, setOnglet] = useState('lits')
  const [erreur, setErreur] = useState('')

  useEffect(() => {
    if (!estGestionnaire) return
    api.get('/cliniques/ma-clinique')
      .then(({ data }) => setClinique(data))
      .catch((err) => {
        if (err.response?.status === 404) setClinique(null)
        else setErreur(messageErreur(err))
      })
  }, [estGestionnaire])

  function ficheEnregistree(data) {
    const premiereFois = clinique === null
    setClinique(data)
    // après la création, on passe directement aux lits
    if (premiereFois) setOnglet('lits')
  }

  return (
    <div className="page-haut">
      <div className="carte tres-large">
        <div className="entete">
          <div>
            <h1 className="logo">AmbuGo</h1>
            <p className="note">Espace clinique{clinique ? ` · ${clinique.nom}` : ''}</p>
          </div>
          <button className="petit" onClick={() => auth.signoutRedirect()}>Se déconnecter</button>
        </div>

        {!estGestionnaire ? (
          <div className="erreur">Cette page est réservée aux gestionnaires de clinique.</div>
        ) : erreur ? (
          <div className="erreur">{erreur}</div>
        ) : clinique === undefined ? (
          <p className="note">Chargement…</p>
        ) : clinique === null ? (
          <>
            <h2 className="titre-page">Créez la fiche de votre clinique</h2>
            <p className="note">Les clients la verront quand ils choisissent leur destination.</p>
            <FicheClinique clinique={null} onEnregistree={ficheEnregistree} />
          </>
        ) : (
          <>
            <div className="onglets" role="tablist">
              {Object.entries(ONGLETS).map(([cle, libelle]) => (
                <button key={cle} type="button" role="tab" aria-selected={onglet === cle}
                        className={onglet === cle ? 'actif' : ''} onClick={() => setOnglet(cle)}>
                  {libelle}
                </button>
              ))}
            </div>

            {onglet === 'admissions' && (
              <section className="validation">
                <h2>Demandes d'admission</h2>
                <p className="note">
                  Bientôt : les patients transportés vers votre clinique apparaîtront ici (AMB-37).
                </p>
              </section>
            )}
            {onglet === 'lits' && <LitsSpecialites />}
            {onglet === 'fiche' && <FicheClinique clinique={clinique} onEnregistree={ficheEnregistree} />}
          </>
        )}
      </div>
    </div>
  )
}
