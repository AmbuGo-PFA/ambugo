import { Fragment, useState } from 'react'
import api, { messageErreur } from '../api.js'
import OffresDemande from './OffresDemande.jsx'
import SuiviMission, { STATUTS_MISSION } from './SuiviMission.jsx'
import ReponseClinique from './ReponseClinique.jsx'
import { EtapesLigne, ListeRepliee, mad, quand, useChargement, useContacts } from './ux.jsx'

export const STATUTS = {
  EN_ATTENTE_OFFRES: "En attente d'offres",
  CONFIRMEE: 'Confirmée',
  EN_COURS: 'En cours',
  TERMINEE: 'Terminée',
  ANNULEE: 'Annulée',
}

export const TYPES = { ASSIS: 'Assis', ALLONGE: 'Allongé', MEDICALISE: 'Médicalisé' }

const FINIS = ['TERMINEE', 'ANNULEE']

/**
 * Les demandes du client connecté :
 * - en haut, le transport en cours (offres à choisir, ou ambulancier réservé avec ses coordonnées et les étapes) ;
 * - en dessous, l'historique compact, du plus récent au plus ancien.
 * Rechargé toutes les 10 secondes. `rafraichir` change à chaque nouvelle demande.
 */
export default function MesDemandes({ rafraichir }) {
  const [demandes, erreurD, rechargerD] = useChargement(`/demandes/mes-demandes?r=${rafraichir}`, 10000)
  const [listeReservations, erreurR, rechargerR] = useChargement(`/reservations/mes-reservations?r=${rafraichir}`, 10000)
  const [erreur, setErreur] = useState('')
  const [ouverte, setOuverte] = useState(null) // demande de l'historique dont on affiche le suivi (pour noter)

  const reservations = Object.fromEntries((listeReservations ?? []).map((r) => [r.demandeId, r]))
  const enCours = (demandes ?? []).filter((d) => {
    const r = reservations[d.id]
    return r ? !FINIS.includes(r.statut) : d.statut === 'EN_ATTENTE_OFFRES'
  })
  const historique = (demandes ?? []).filter((d) => !enCours.includes(d))
  const contacts = useContacts(enCours.map((d) => reservations[d.id]?.ambulancierId))

  function recharger() { rechargerD(); rechargerR() }

  async function annuler(id) {
    if (!window.confirm('Annuler cette demande ?')) return
    setErreur('')
    try {
      await api.put(`/demandes/${id}/annuler`)
      recharger()
    } catch (err) {
      setErreur(messageErreur(err))
    }
  }

  const probleme = erreur || erreurD || erreurR
  return (
    <div className="ux-page">
      <div className="ux-principal">
        {probleme && <div className="erreur">{probleme}</div>}
        {demandes === null && !probleme && <p className="note">Chargement…</p>}
        {demandes && enCours.length === 0 && (
          <section className="ux-carte">
            <h2>Aucun transport en cours</h2>
            <div className="ux-discret" style={{ marginTop: 6 }}>Faites une demande dans l'onglet « Demander ».</div>
          </section>
        )}

        {enCours.map((d) => {
          const r = reservations[d.id]
          const contact = r && contacts[r.ambulancierId]
          return (
            <section key={d.id} className="ux-carte en-cours" aria-label="Transport en cours">
              <div className="ux-entete">
                <span className="ux-etiquette">{r ? 'TRANSPORT EN COURS' : 'DEMANDE EN COURS'}</span>
                <span className="ux-discret">Envoyée {quand(d.dateCreation)} · {TYPES[d.typeTransport]}</span>
                {!r && (
                  <button type="button" className="petit refuser" style={{ marginLeft: 'auto' }} onClick={() => annuler(d.id)}>
                    Annuler la demande
                  </button>
                )}
              </div>
              <div className="ux-trajet" style={{ marginTop: 12 }}>
                <div className="depart">{d.adresseDepart}</div>
                <div className="arrivee">{d.adresseDestination}</div>
                <div className="ux-discret">Souhaitée {quand(d.dateSouhaitee)}</div>
              </div>

              {r ? (
                <div className="ux-encadre">
                  <div className="ux-colonnes" style={{ marginTop: 0 }}>
                    <div>
                      <div className="ux-discret">Votre ambulancier</div>
                      <div className="ux-nom">{contact ? `${contact.prenom} ${contact.nom}` : r.nomAmbulancier}</div>
                      {contact?.telephone && <a className="ux-tel" href={`tel:${contact.telephone}`}>{contact.telephone}</a>}
                    </div>
                    <div style={{ flex: '0 1 auto', textAlign: 'right' }}>
                      <div className="ux-nom">{mad(r.prix)}</div>
                      <div className="ux-discret">Réservé {quand(r.dateCreation)}</div>
                    </div>
                  </div>
                  <EtapesLigne reservation={r} />
                  {d.cliniqueId && <ReponseClinique demandeId={d.id} />}
                </div>
              ) : (
                <OffresDemande demandeId={d.id} onReservee={recharger} />
              )}
            </section>
          )
        })}
      </div>

      <div className="ux-cote">
        <section className="ux-carte">
          <h2>Historique</h2>
          <ListeRepliee elements={historique} combien={4} vide="Pas encore d'ancien transport." rendu={(d) => {
            const r = reservations[d.id]
            const statut = r ? STATUTS_MISSION[r.statut] : STATUTS[d.statut]
            const aNoter = r?.statut === 'TERMINEE' && r.noteDonnee == null
            return (
              <Fragment key={d.id}>
                <div className="ux-ligne-liste">
                  <div className="haut">
                    <b>{quand(d.dateCreation)} · {statut}</b>
                    <span>{r ? mad(r.prix) : '—'}</span>
                  </div>
                  <div className="ux-discret">
                    {d.adresseDepart} → {d.adresseDestination}
                    {r ? ` · ${r.nomAmbulancier}` : ''}
                    {r?.noteDonnee != null ? ` · ★ ${r.noteDonnee}` : ''}
                  </div>
                  {aNoter && (
                    <button type="button" className="ux-lien" onClick={() => setOuverte(ouverte === d.id ? null : d.id)}>
                      {ouverte === d.id ? 'Fermer' : "Noter l'ambulancier"}
                    </button>
                  )}
                </div>
                {aNoter && ouverte === d.id && <SuiviMission reservationId={r.id} onChange={recharger} />}
              </Fragment>
            )
          }} />
        </section>
      </div>
    </div>
  )
}
