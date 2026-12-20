import { useState } from 'react'
import api, { messageErreur } from '../../api.js'
import { TYPES } from '../MesDemandes.jsx'
import { EtapesLigne, ListeRepliee, mad, quand } from '../ux.jsx'

/** Libellé du gros bouton pour passer à l'étape suivante (AMB-36). */
const SUIVANTE = {
  CONFIRMEE: ['EN_ROUTE', 'Je suis en route'],
  EN_ROUTE: ['PRIS_EN_CHARGE', 'Patient pris en charge'],
  PRIS_EN_CHARGE: ['ARRIVE', 'Arrivé à destination'],
  ARRIVE: ['TERMINEE', 'Terminer la mission'],
}

/**
 * La mission en cours, en grand et en haut de l'espace ambulancier :
 * nom et téléphone du client, trajet, étapes, et UN bouton pour l'étape suivante.
 */
export function MissionEnCours({ mission, contact, onChange }) {
  const [envoi, setEnvoi] = useState(false)
  const [erreur, setErreur] = useState('')
  const suivante = SUIVANTE[mission.statut]

  async function avancer() {
    setErreur('')
    setEnvoi(true)
    try {
      const { data } = await api.put(`/reservations/${mission.id}/statut`, { statut: suivante[0] })
      onChange(data)
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(false)
    }
  }

  const nom = mission.nomClient || (contact ? `${contact.prenom} ${contact.nom}` : 'Client')
  return (
    <section className="ux-carte en-cours" aria-label="Mission en cours">
      <div className="ux-entete">
        <span className="ux-etiquette">MISSION EN COURS</span>
        <span className="ux-discret">Réservée {quand(mission.dateCreation)} · {mad(mission.prix)}</span>
      </div>
      <div className="ux-colonnes">
        <div>
          <div className="ux-discret">Client</div>
          <div className="ux-nom">{nom}</div>
          {contact?.telephone && <a className="ux-tel" href={`tel:${contact.telephone}`}>{contact.telephone}</a>}
        </div>
        <div className="ux-trajet">
          <div className="depart">{mission.adresseDepart ?? `Demande n° ${mission.demandeId}`}</div>
          {mission.adresseDestination && <div className="arrivee">{mission.adresseDestination}</div>}
          <div className="ux-discret">
            {TYPES[mission.typeTransport] ?? ''}{mission.dateSouhaitee ? ` · souhaitée ${quand(mission.dateSouhaitee)}` : ''}
          </div>
        </div>
      </div>
      <EtapesLigne reservation={mission} />
      {erreur && <div className="message-erreur" role="alert" style={{ marginBottom: 10 }}>{erreur}</div>}
      {suivante && (
        <button type="button" className="ux-gros-bouton" disabled={envoi} onClick={avancer}>
          {envoi ? 'Envoi…' : suivante[1]}
        </button>
      )}
    </section>
  )
}

/** Historique de l'ambulancier : missions terminées ou annulées, et offres passées (non retenues, expirées). */
export function Historique({ missions, offres }) {
  const [onglet, setOnglet] = useState('missions')
  const finies = (missions ?? []).filter((m) => m.statut === 'TERMINEE' || m.statut === 'ANNULEE')
  const passees = (offres ?? []).filter((o) => o.statut !== 'PROPOSEE' && o.statut !== 'ACCEPTEE')
  const LIBELLES = { REFUSEE: 'Non retenue', EXPIREE: 'Expirée' }

  return (
    <section className="ux-carte">
      <h2>Historique</h2>
      <div className="ux-onglets" role="group" aria-label="Historique">
        <button type="button" className={onglet === 'missions' ? 'actif' : ''} aria-pressed={onglet === 'missions'}
                onClick={() => setOnglet('missions')}>Missions finies</button>
        <button type="button" className={onglet === 'offres' ? 'actif' : ''} aria-pressed={onglet === 'offres'}
                onClick={() => setOnglet('offres')}>Offres passées</button>
      </div>
      {onglet === 'missions' ? (
        <ListeHistorique elements={finies} vide="Aucune mission terminée pour l'instant." rendu={(m) => (
          <div key={m.id} className="ux-ligne-liste">
            <div className="haut"><b>{m.nomClient ?? `Demande n° ${m.demandeId}`}</b><span>{mad(m.prix)}</span></div>
            <div className="ux-discret">
              {quand(m.dateCreation)}{m.adresseDepart ? ` · ${m.adresseDepart} → ${m.adresseDestination}` : ''}
              {m.statut === 'ANNULEE' ? ' · annulée' : m.noteDonnee != null ? ` · ★ ${m.noteDonnee}` : ''}
            </div>
          </div>
        )} />
      ) : (
        <ListeHistorique elements={passees} vide="Aucune offre passée." rendu={(o) => (
          <div key={o.id} className="ux-ligne-liste">
            <div className="haut"><b>{mad(o.prix)}</b><span className="ux-badge gris">{LIBELLES[o.statut] ?? o.statut}</span></div>
            <div className="ux-discret">
              {quand(o.dateCreation)}{o.nomClient ? ` · ${o.nomClient}` : ''}
              {o.adresseDepart ? ` · ${o.adresseDepart} → ${o.adresseDestination}` : ` · demande n° ${o.demandeId}`}
            </div>
          </div>
        )} />
      )}
    </section>
  )
}

function ListeHistorique(props) {
  // composant séparé pour que « Voir tout » se replie quand on change d'onglet
  return <ListeRepliee {...props} />
}
