import { useEffect, useState } from 'react'
import api, { messageErreur } from '../api.js'

/** Les étapes d'une mission, dans l'ordre (StatutMission de reservation-service). */
export const ETAPES = [
  ['CONFIRMEE', 'Réservation confirmée'],
  ['EN_ROUTE', "L'ambulancier est en route"],
  ['PRIS_EN_CHARGE', 'Patient pris en charge'],
  ['ARRIVE', 'Arrivé à destination'],
  ['TERMINEE', 'Mission terminée'],
]

export const STATUTS_MISSION = {
  CONFIRMEE: 'Confirmée',
  EN_ROUTE: 'En route',
  PRIS_EN_CHARGE: 'Pris en charge',
  ARRIVE: 'Arrivé',
  TERMINEE: 'Terminée',
  ANNULEE: 'Annulée',
}

/** Libellé du bouton de l'ambulancier pour passer à chaque étape (AMB-36). */
const BOUTONS = {
  EN_ROUTE: 'Je suis en route',
  PRIS_EN_CHARGE: 'Patient pris en charge',
  ARRIVE: 'Arrivé à destination',
  TERMINEE: 'Terminer la mission',
}

function heure(iso) {
  return new Date(iso).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })
}

function etoiles(n) {
  return '★'.repeat(n) + '☆'.repeat(5 - n)
}

/**
 * Suivi d'une réservation : les étapes déjà passées (avec leur heure) et celles à venir.
 * - ambulancier (pourAmbulancier) : un bouton fait passer la mission à l'étape suivante (AMB-36) ;
 * - client : à la fin de la mission, il note l'ambulancier de 1 à 5 (AMB-35).
 * Rechargé toutes les 15 secondes ; onChange reçoit la réservation à jour.
 */
export default function SuiviMission({ reservationId, pourAmbulancier = false, onChange }) {
  const [reservation, setReservation] = useState(null)
  const [erreur, setErreur] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const [note, setNote] = useState(0)
  const [commentaire, setCommentaire] = useState('')

  function mettreAJour(data) {
    setReservation(data)
    onChange?.(data)
  }

  useEffect(() => {
    let actif = true
    const charger = () =>
      api.get(`/reservations/${reservationId}`)
        .then(({ data }) => { if (actif) { mettreAJour(data); setErreur('') } })
        .catch((err) => { if (actif) setErreur(messageErreur(err)) })
    charger()
    const rechargement = setInterval(charger, 15000)
    return () => { actif = false; clearInterval(rechargement) }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [reservationId])

  async function envoyer(requete) {
    setErreur('')
    setEnvoi(true)
    try {
      await requete()
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(false)
    }
  }

  const avancer = (statut) => envoyer(async () => {
    const { data } = await api.put(`/reservations/${reservationId}/statut`, { statut })
    mettreAJour(data)
  })

  const noter = (e) => {
    e.preventDefault()
    envoyer(async () => {
      await api.post(`/reservations/${reservationId}/avis`, { note, commentaire: commentaire.trim() || null })
      mettreAJour({ ...reservation, noteDonnee: note })
    })
  }

  if (!reservation) return erreur ? <div className="erreur">{erreur}</div> : <p className="note">Chargement…</p>

  // date de chaque étape déjà atteinte
  const dates = Object.fromEntries(reservation.etapes.map((e) => [e.statut, e.date]))
  const position = ETAPES.findIndex(([s]) => s === reservation.statut)
  const suivante = position >= 0 && position < ETAPES.length - 1 ? ETAPES[position + 1][0] : null
  const classeBouton = pourAmbulancier ? 'bouton-petit' : 'petit'

  return (
    <div className="suivi">
      {erreur && <div className="erreur">{erreur}</div>}
      {reservation.statut === 'ANNULEE' && <div className="erreur">Cette mission a été annulée.</div>}
      <ol className="etapes">
        {ETAPES.map(([statut, libelle]) => (
          <li key={statut} className={dates[statut] ? 'faite' : ''}>
            <span className="puce" aria-hidden="true" />
            <span>{libelle}</span>
            {dates[statut] && <span className="note">{heure(dates[statut])}</span>}
          </li>
        ))}
      </ol>

      {pourAmbulancier && suivante && (
        <button type="button" className={classeBouton} disabled={envoi} onClick={() => avancer(suivante)}>
          {BOUTONS[suivante]}
        </button>
      )}

      {!pourAmbulancier && reservation.statut === 'TERMINEE' && (
        reservation.noteDonnee != null ? (
          <p className="note">Votre note : <span className="etoiles">{etoiles(reservation.noteDonnee)}</span> Merci !</p>
        ) : (
          <form className="notation" onSubmit={noter}>
            <b>Notez {reservation.nomAmbulancier ?? "l'ambulancier"}</b>
            <div className="choix-etoiles" role="radiogroup" aria-label="Note de 1 à 5">
              {[1, 2, 3, 4, 5].map((n) => (
                <button key={n} type="button" role="radio" aria-checked={note === n} aria-label={`${n} sur 5`}
                        className={n <= note ? 'pleine' : ''} onClick={() => setNote(n)}>★</button>
              ))}
            </div>
            <input placeholder="Un commentaire (facultatif)" value={commentaire} maxLength={500}
                   onChange={(e) => setCommentaire(e.target.value)} />
            <button className="petit" disabled={note === 0 || envoi}>Envoyer ma note</button>
          </form>
        )
      )}
    </div>
  )
}
