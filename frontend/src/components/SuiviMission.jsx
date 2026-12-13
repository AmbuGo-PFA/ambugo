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

function heure(iso) {
  return new Date(iso).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })
}

/**
 * Suivi d'une réservation : les étapes déjà passées (avec leur heure) et celles à venir.
 * Rechargé toutes les 15 secondes, pour voir l'ambulancier avancer (AMB-36).
 */
export default function SuiviMission({ reservationId }) {
  const [reservation, setReservation] = useState(null)
  const [erreur, setErreur] = useState('')

  useEffect(() => {
    let actif = true
    const charger = () =>
      api.get(`/reservations/${reservationId}`)
        .then(({ data }) => { if (actif) { setReservation(data); setErreur('') } })
        .catch((err) => { if (actif) setErreur(messageErreur(err)) })
    charger()
    const rechargement = setInterval(charger, 15000)
    return () => { actif = false; clearInterval(rechargement) }
  }, [reservationId])

  if (erreur) return <div className="erreur">{erreur}</div>
  if (!reservation) return <p className="note">Chargement…</p>

  // date de chaque étape déjà atteinte
  const dates = Object.fromEntries(reservation.etapes.map((e) => [e.statut, e.date]))

  return (
    <div className="suivi">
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
    </div>
  )
}
