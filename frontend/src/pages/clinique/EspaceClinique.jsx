import { useCallback, useEffect, useState } from 'react'
import { useAuth } from 'react-oidc-context'
import api, { messageErreur } from '../../api.js'
import { rolesDuToken } from '../../auth/oidcConfig.js'
import AppLayout, { TitrePage } from '../../components/AppLayout.jsx'
import Admissions from '../../components/clinique/Admissions.jsx'
import FicheClinique from '../../components/clinique/FicheClinique.jsx'
import LitsSpecialites from '../../components/clinique/LitsSpecialites.jsx'

const ONGLETS = [
  { cle: 'admissions', libelle: "Demandes d'admission" },
  { cle: 'lits', libelle: 'Lits et spécialités' },
  { cle: 'fiche', libelle: 'Ma clinique' },
]

/** Résumé des lits libres par service (colonne de droite de la maquette « Clinique »). */
function ResumeLits({ clinique }) {
  const specialites = clinique.specialites ?? []
  const total = specialites.reduce((n, s) => n + s.litsTotal, 0)
  return (
    <section className="app-carte lits-resume">
      <h2>Lits libres</h2>
      <div className="total">{clinique.litsLibres} <span>sur {total}</span></div>
      <div style={{ marginTop: 12 }}>
        {specialites.length === 0 && <p className="note">Ajoutez vos services dans « Lits et spécialités ».</p>}
        {specialites.map((s) => (
          <div key={s.id} className="ligne">
            <b>{s.nom}</b>
            <span className={s.litsLibres === 0 ? 'vide' : ''}>{s.litsLibres} / {s.litsTotal} libres</span>
            <span className="jauge" aria-hidden="true">
              <span style={{ width: `${s.litsTotal ? Math.round((s.litsLibres / s.litsTotal) * 100) : 0}%` }} />
            </span>
          </div>
        ))}
      </div>
    </section>
  )
}

/**
 * Espace du gestionnaire de clinique (AMB-38, AMB-37), mise en page des maquettes AMB-50.
 * Sans fiche (GET /cliniques/ma-clinique → 404), on affiche d'abord le formulaire de création.
 */
export default function EspaceClinique() {
  const auth = useAuth()
  const estGestionnaire = rolesDuToken(auth.user).includes('GESTIONNAIRE_CLINIQUE')
  // undefined = chargement, null = pas encore de fiche
  const [clinique, setClinique] = useState(undefined)
  const [onglet, setOnglet] = useState('admissions')
  const [erreur, setErreur] = useState('')
  const [aTraiter, setATraiter] = useState(0) // compteur sur l'onglet « Demandes d'admission »

  const charger = useCallback(() => {
    api.get('/cliniques/ma-clinique')
      .then(({ data }) => setClinique(data))
      .catch((err) => {
        if (err.response?.status === 404) setClinique(null)
        else setErreur(messageErreur(err))
      })
  }, [])

  useEffect(() => {
    if (estGestionnaire) charger()
  }, [estGestionnaire, charger])

  function ficheEnregistree(data) {
    const premiereFois = clinique === null
    setClinique(data)
    // après la création, on passe directement aux lits
    if (premiereFois) setOnglet('lits')
  }

  const aUneFiche = estGestionnaire && !erreur && clinique

  return (
    <AppLayout espace="Clinique" sousTitre={clinique?.nom}
               onglets={aUneFiche ? ONGLETS.map((o) => (o.cle === 'admissions' ? { ...o, compteur: aTraiter } : o)) : []} actif={onglet} onOnglet={setOnglet}>
      {!estGestionnaire ? (
        <div className="erreur">Cette page est réservée aux gestionnaires de clinique.</div>
      ) : erreur ? (
        <div className="erreur">{erreur}</div>
      ) : clinique === undefined ? (
        <p className="note">Chargement…</p>
      ) : clinique === null ? (
        <>
          <TitrePage titre="Créez la fiche de votre clinique">
            Les clients la verront quand ils choisissent leur destination.
          </TitrePage>
          <section className="app-carte"><FicheClinique clinique={null} onEnregistree={ficheEnregistree} /></section>
        </>
      ) : onglet === 'admissions' ? (
        <>
          <TitrePage titre="Demandes d'admission">
            Elles arrivent quand un client réserve un ambulancier pour venir chez vous.
          </TitrePage>
          <div className="ux-page">
            <Admissions onChange={charger} onCompte={setATraiter} />
            <div className="ux-cote"><ResumeLits clinique={clinique} /></div>
          </div>
        </>
      ) : onglet === 'lits' ? (
        <>
          <TitrePage titre="Lits et spécialités">Les clients voient vos lits libres quand ils choisissent une clinique.</TitrePage>
          <LitsSpecialites />
        </>
      ) : (
        <>
          <TitrePage titre="Ma clinique">Nom, adresse, téléphone et position sur la carte.</TitrePage>
          <section className="app-carte"><FicheClinique clinique={clinique} onEnregistree={ficheEnregistree} /></section>
        </>
      )}
    </AppLayout>
  )
}
