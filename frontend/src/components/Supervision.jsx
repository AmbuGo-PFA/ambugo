import { useEffect, useState } from 'react'
import api, { messageErreur } from '../api.js'
import { TYPES } from './MesDemandes.jsx'
import { STATUTS_MISSION } from './SuiviMission.jsx'

const ORDRE_MISSIONS = ['CONFIRMEE', 'EN_ROUTE', 'PRIS_EN_CHARGE', 'ARRIVE', 'TERMINEE', 'ANNULEE']

function mad(valeur) {
  return valeur == null ? '—' : `${Number(valeur).toFixed(2)} MAD`
}

function pourcent(valeur) {
  return valeur == null ? '—' : `${Number(valeur).toFixed(0)} %`
}

/** Une ligne de graphique en barres : libellé, barre proportionnelle, valeur. */
function Barres({ titre, lignes }) {
  const max = Math.max(1, ...lignes.map(([, n]) => n))
  return (
    <div className="graphique">
      <h3>{titre}</h3>
      {lignes.map(([libelle, n]) => (
        <div key={libelle} className="barre-ligne">
          <span className="barre-libelle">{libelle}</span>
          <span className="barre-piste" aria-hidden="true">
            <span className="barre" style={{ width: `${(n / max) * 100}%` }} />
          </span>
          <span className="barre-valeur">{n}</span>
        </div>
      ))}
    </div>
  )
}

/**
 * AMB-51 : écran de supervision de l'administrateur.
 * Chiffres d'AMB-44 : GET /ambulances/statistiques et GET /reservations/statistiques.
 * Un service en panne n'empêche pas d'afficher les chiffres de l'autre. Rechargé toutes les 30 s.
 */
export default function Supervision() {
  const [ambulances, setAmbulances] = useState(null)
  const [activite, setActivite] = useState(null)
  const [erreurs, setErreurs] = useState([])

  useEffect(() => {
    let actif = true
    const charger = () =>
      Promise.allSettled([api.get('/ambulances/statistiques'), api.get('/reservations/statistiques')])
        .then(([a, r]) => {
          if (!actif) return
          const problemes = []
          if (a.status === 'fulfilled') setAmbulances(a.value.data)
          else problemes.push(`Ambulances : ${messageErreur(a.reason)}`)
          if (r.status === 'fulfilled') setActivite(r.value.data)
          else problemes.push(`Réservations : ${messageErreur(r.reason)}`)
          setErreurs(problemes)
        })
    charger()
    const minuterie = setInterval(charger, 30000)
    return () => { actif = false; clearInterval(minuterie) }
  }, [])

  const chiffres = [
    ['Ambulanciers actifs', ambulances?.enLigne, ambulances ? `sur ${ambulances.total} ambulances` : ''],
    ['Demandes reçues', activite?.demandesRecues, activite ? `${activite.offresProposees} offres proposées` : ''],
    ['Réservations', activite?.reservations, activite ? `taux ${pourcent(activite.tauxReservation)}` : ''],
    ['Missions terminées', activite?.missionsTerminees, activite ? mad(activite.montantMissionsTerminees) : ''],
    ['Prix moyen', activite ? mad(activite.prixMoyen) : undefined, 'par réservation'],
    ['Note moyenne', activite ? (activite.noteMoyenne == null ? '—' : `★ ${Number(activite.noteMoyenne).toFixed(1)}`) : undefined,
      activite ? `${activite.nombreAvis} avis` : ''],
  ]

  return (
    <section className="validation supervision">
      <h2>Supervision</h2>
      {erreurs.map((e) => <div key={e} className="erreur">{e}</div>)}

      <div className="tuiles">
        {chiffres.map(([libelle, valeur, detail]) => (
          <div key={libelle} className="tuile">
            <span className="tuile-libelle">{libelle}</span>
            <b className="tuile-valeur">{valeur ?? '…'}</b>
            <span className="tuile-detail">{detail}</span>
          </div>
        ))}
      </div>

      <div className="graphiques">
        {activite && (
          <Barres titre="Réservations par étape"
                  lignes={ORDRE_MISSIONS.map((s) => [STATUTS_MISSION[s], activite.reservationsParStatut?.[s] ?? 0])} />
        )}
        {ambulances && (
          <Barres titre="Ambulances par type"
                  lignes={Object.keys(TYPES).map((t) => [TYPES[t], ambulances.parType?.[t] ?? 0])} />
        )}
      </div>
      {ambulances && (
        <p className="note">
          {ambulances.disponibles} ambulance{ambulances.disponibles > 1 ? 's' : ''} disponible{ambulances.disponibles > 1 ? 's' : ''},
          dont {ambulances.enLigne} en ligne (position de moins de 10 minutes).
        </p>
      )}
    </section>
  )
}
