import { useState } from 'react'
import api, { messageErreur } from '../../api.js'
import { TYPES } from '../MesDemandes.jsx'
import { ilYa, mad, quand, useChargement } from '../ux.jsx'

/** Une demande arrivée depuis moins de 5 minutes, sans prix envoyé, est « Nouvelle ». */
const NOUVELLE_SECONDES = 300

/**
 * Demandes proches transmises à l'ambulancier (GET /ambulances/demandes-proches, AMB-28),
 * la dernière arrivée en premier, et envoi d'un prix libre (POST /offres, AMB-30).
 * offres : mes offres (pour afficher « Prix envoyé » même après un rechargement de la page).
 * Les demandes déjà réservées par un autre ambulancier n'arrivent plus ici (reservation.confirmee).
 */
export default function DemandesProches({ offres, onOffreEnvoyee }) {
  const [demandes, erreurChargement] = useChargement('/ambulances/demandes-proches', 10000)
  const [ouverte, setOuverte] = useState(null) // demande dont le formulaire de prix est ouvert
  const [prix, setPrix] = useState('')
  const [message, setMessage] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const [erreur, setErreur] = useState('')

  const offreDe = Object.fromEntries((offres ?? []).map((o) => [o.demandeId, o]))

  function ouvrir(id) {
    setOuverte(ouverte === id ? null : id)
    setPrix('')
    setMessage('')
    setErreur('')
  }

  async function proposer(e, demandeId) {
    e.preventDefault()
    setErreur('')
    setEnvoi(true)
    try {
      await api.post('/offres', { demandeId, prix: Number(prix), message: message.trim() || null })
      setOuverte(null)
      onOffreEnvoyee()
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(false)
    }
  }

  const nouvelles = (demandes ?? []).filter((d) => !offreDe[d.demandeId] && d.secondesDepuisReception < NOUVELLE_SECONDES)

  return (
    <section className="ux-carte">
      <div className="ux-entete">
        <h2>Demandes proches</h2>
        {nouvelles.length > 0 && (
          <span className="ux-nouvelle">{nouvelles.length} nouvelle{nouvelles.length > 1 ? 's' : ''}</span>
        )}
        <span className="ux-droite">La plus récente en premier</span>
      </div>
      {(erreur || erreurChargement) && (
        <div className="message-erreur" role="alert" style={{ marginTop: 10 }}>{erreur || erreurChargement}</div>
      )}
      {demandes === null && !erreurChargement && <div className="ux-discret" style={{ marginTop: 8 }}>Chargement…</div>}
      {demandes?.length === 0 && (
        <div className="ux-discret" style={{ marginTop: 8 }}>
          Aucune demande pour l'instant. Restez disponible : les nouvelles demandes proches apparaîtront ici.
        </div>
      )}

      {demandes?.map((d) => {
        const offre = offreDe[d.demandeId]
        const nouvelle = !offre && d.secondesDepuisReception < NOUVELLE_SECONDES
        return (
          <div key={d.demandeId} className={`ux-demande${nouvelle ? ' nouvelle' : ''}`}>
            <div className="ux-infos">
              <div className="ux-ligne">
                {nouvelle && <span className="ux-nouvelle">Nouvelle</span>}
                <span>Reçue {ilYa(d.secondesDepuisReception)}</span>
                <span className="ux-badge bleu">{TYPES[d.typeTransport]}</span>
                <span>à {d.distanceKm} km</span>
              </div>
              <div className="ux-titre">
                <b>{d.nomClient ?? 'Client'}</b> · {d.adresseDepart} → {d.adresseDestination}
              </div>
              <div className="ux-discret">Souhaitée {quand(d.dateSouhaitee)}</div>
            </div>

            {offre ? (
              <span className={`ux-badge ${offre.statut === 'PROPOSEE' ? 'bleu' : 'gris'}`}>
                {offre.statut === 'PROPOSEE' ? `Prix envoyé : ${mad(offre.prix)}` : 'Offre expirée'}
              </span>
            ) : ouverte !== d.demandeId && (
              <button type="button" className="petit" onClick={() => ouvrir(d.demandeId)}>Proposer mon prix</button>
            )}

            {!offre && ouverte === d.demandeId && (
              <form className="ux-prix-form" onSubmit={(e) => proposer(e, d.demandeId)}>
                <div className="champ">
                  <label htmlFor={`prix-${d.demandeId}`}>Votre prix (MAD)</label>
                  <input id={`prix-${d.demandeId}`} type="number" min="1" max="100000" step="0.01"
                         value={prix} onChange={(e) => setPrix(e.target.value)} required autoFocus />
                </div>
                <div className="champ">
                  <label htmlFor={`message-${d.demandeId}`}>Message (facultatif)</label>
                  <input id={`message-${d.demandeId}`} maxLength={255} value={message}
                         placeholder="Ex. J'arrive dans 10 minutes" onChange={(e) => setMessage(e.target.value)} />
                </div>
                <button type="button" className="petit refuser" onClick={() => ouvrir(d.demandeId)}>Annuler</button>
                <button type="submit" className="petit" disabled={envoi}>{envoi ? 'Envoi…' : 'Envoyer mon prix'}</button>
              </form>
            )}
          </div>
        )
      })}
    </section>
  )
}
