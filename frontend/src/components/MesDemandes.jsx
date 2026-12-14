import { Fragment, useEffect, useState } from 'react'
import api, { messageErreur } from '../api.js'
import OffresDemande from './OffresDemande.jsx'
import SuiviMission, { STATUTS_MISSION } from './SuiviMission.jsx'
import ReponseClinique from './ReponseClinique.jsx'

export const STATUTS = {
  EN_ATTENTE_OFFRES: "En attente d'offres",
  CONFIRMEE: 'Confirmée',
  EN_COURS: 'En cours',
  TERMINEE: 'Terminée',
  ANNULEE: 'Annulée',
}

export const TYPES = { ASSIS: 'Assis', ALLONGE: 'Allongé', MEDICALISE: 'Médicalisé' }

function formaterDate(iso) {
  return new Date(iso).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' })
}

/**
 * Liste des demandes du client connecté (la plus récente en premier).
 * `rafraichir` change à chaque nouvelle demande, ce qui recharge la liste.
 */
export default function MesDemandes({ rafraichir }) {
  const [demandes, setDemandes] = useState(null)
  const [erreur, setErreur] = useState('')
  const [ouverte, setOuverte] = useState(null) // demande dont on affiche les offres ou le suivi
  const [reservations, setReservations] = useState({}) // réservation de chaque demande, par demandeId

  useEffect(() => {
    api.get('/demandes/mes-demandes')
      .then(({ data }) => setDemandes(data))
      .catch((err) => setErreur(messageErreur(err)))
    api.get('/reservations/mes-reservations')
      .then(({ data }) => setReservations(Object.fromEntries(data.map((r) => [r.demandeId, r]))))
      .catch((err) => setErreur(messageErreur(err)))
  }, [rafraichir])

  /** Une offre vient d'être choisie : on passe la demande en suivi. */
  function reservee(reservation) {
    setReservations((liste) => ({ ...liste, [reservation.demandeId]: reservation }))
  }

  async function annuler(id) {
    if (!window.confirm('Annuler cette demande ?')) return
    setErreur('')
    try {
      const { data } = await api.put(`/demandes/${id}/annuler`)
      setDemandes((liste) => liste.map((d) => (d.id === id ? data : d)))
    } catch (err) {
      setErreur(messageErreur(err))
    }
  }

  return (
    <section className="validation">
      <h2>Toutes vos demandes</h2>
      {erreur && <div className="erreur">{erreur}</div>}
      {demandes === null && !erreur && <p className="note">Chargement…</p>}
      {demandes?.length === 0 && <p className="note">Vous n'avez encore fait aucune demande.</p>}

      {demandes?.map((d) => {
        const r = reservations[d.id]
        // demande-service n'écoute pas encore reservation.confirmee : une demande réservée garde
        // son statut EN_ATTENTE_OFFRES chez lui, donc on se fie à la réservation.
        const enAttente = d.statut === 'EN_ATTENTE_OFFRES' && !r
        return (
        <Fragment key={d.id}>
        <div className="demande">
          <div>
            <div>
              <b>{d.adresseDepart}</b> → <b>{d.adresseDestination}</b>
            </div>
            <div className="note">
              {formaterDate(d.dateSouhaitee)} · {TYPES[d.typeTransport]}
              {r
                ? <span className="statut statut-CONFIRMEE">{STATUTS_MISSION[r.statut]}</span>
                : <span className={`statut statut-${d.statut}`}>{STATUTS[d.statut]}</span>}
            </div>
            {r && (
              <div className="note">
                {r.nomAmbulancier} · {Number(r.prix).toFixed(2)} MAD
              </div>
            )}
            {/* AMB-37 : réponse de la clinique AmbuGo de destination */}
            {r && d.cliniqueId && <ReponseClinique demandeId={d.id} />}
          </div>
          {r && (
            <div className="actions">
              <button className="petit" aria-expanded={ouverte === d.id}
                      onClick={() => setOuverte(ouverte === d.id ? null : d.id)}>
                {ouverte === d.id ? 'Masquer le suivi' : 'Suivre'}
              </button>
            </div>
          )}
          {enAttente && (
            <div className="actions">
              <button className="petit" aria-expanded={ouverte === d.id}
                      onClick={() => setOuverte(ouverte === d.id ? null : d.id)}>
                {ouverte === d.id ? 'Masquer les offres' : 'Voir les offres'}
              </button>
              <button className="petit refuser" onClick={() => annuler(d.id)}>Annuler</button>
            </div>
          )}
        </div>
        {ouverte === d.id && enAttente && <OffresDemande demandeId={d.id} onReservee={reservee} />}
        {ouverte === d.id && r && <SuiviMission reservationId={r.id} onChange={reservee} />}
        </Fragment>
        )
      })}
    </section>
  )
}
