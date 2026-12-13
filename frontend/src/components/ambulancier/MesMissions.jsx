import { Fragment, useEffect, useState } from 'react'
import api, { messageErreur } from '../../api.js'
import SuiviMission, { STATUTS_MISSION } from '../SuiviMission.jsx'

function formaterDate(iso) {
  return new Date(iso).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' })
}

/**
 * Missions de l'ambulancier : les offres que les clients ont choisies (GET /reservations/missions, AMB-31).
 * Rechargées toutes les 15 secondes. Le suivi a un bouton pour passer à l'étape suivante (AMB-36).
 */
export default function MesMissions() {
  const [missions, setMissions] = useState(null)
  const [erreur, setErreur] = useState('')
  const [ouverte, setOuverte] = useState(null) // mission dont on affiche le suivi

  useEffect(() => {
    let actif = true
    const charger = () =>
      api.get('/reservations/missions')
        .then(({ data }) => { if (actif) { setMissions(data); setErreur('') } })
        .catch((err) => { if (actif) setErreur(messageErreur(err)) })
    charger()
    const minuterie = setInterval(charger, 15000)
    return () => { actif = false; clearInterval(minuterie) }
  }, [])

  return (
    <section className="bloc">
      <h2 className="bloc-titre">Mes missions</h2>
      {erreur && <div className="message-erreur" role="alert" style={{ marginTop: 10 }}>{erreur}</div>}
      {missions === null && !erreur && <div className="texte-discret" style={{ marginTop: 8 }}>Chargement…</div>}
      {missions?.length === 0 && (
        <div className="texte-discret" style={{ marginTop: 8 }}>
          Aucune mission pour l'instant. Elle apparaît ici quand un client choisit votre prix.
        </div>
      )}
      {missions?.map((m) => (
        <Fragment key={m.id}>
          <div className="ligne-offre">
            <div>
              <div><b>{Number(m.prix).toFixed(2)} MAD</b> · demande n° {m.demandeId}</div>
              <div className="texte-discret">Réservée le {formaterDate(m.dateCreation)}</div>
            </div>
            <div className="ligne-boutons">
              <span className={`badge-ecran ${m.statut === 'ANNULEE' ? 'badge-neutre' : 'badge-vert'}`}>
                {STATUTS_MISSION[m.statut]}
              </span>
              <button type="button" className="lien-bouton" aria-expanded={ouverte === m.id}
                      onClick={() => setOuverte(ouverte === m.id ? null : m.id)}>
                {ouverte === m.id ? 'Masquer' : 'Suivi'}
              </button>
            </div>
          </div>
          {ouverte === m.id && (
            <SuiviMission reservationId={m.id} pourAmbulancier
                          onChange={(data) => setMissions((liste) => liste.map((x) => (x.id === data.id ? data : x)))} />
          )}
        </Fragment>
      ))}
    </section>
  )
}
