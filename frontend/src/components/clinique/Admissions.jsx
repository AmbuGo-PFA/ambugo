import { useEffect, useState } from 'react'
import api, { messageErreur } from '../../api.js'
import { TYPES } from '../MesDemandes.jsx'
import { ListeRepliee, quand } from '../ux.jsx'

/**
 * AMB-37 : demandes d'admission de la clinique.
 * « À traiter » en haut (la plus récente d'abord), « Traitées » en dessous, repliées.
 * Chaque demande montre le patient, l'ambulancier et le trajet.
 * Accepter prend un lit libre dans le service choisi ; « Refuser… » ouvre le motif (facultatif).
 * Rechargé toutes les 15 secondes. onCompte(n) reçoit le nombre de demandes à traiter (onglet).
 */
export default function Admissions({ onChange, onCompte }) {
  const [admissions, setAdmissions] = useState(null)
  const [specialites, setSpecialites] = useState([])
  const [choix, setChoix] = useState({}) // service choisi pour chaque admission
  const [refus, setRefus] = useState(null) // admission dont le motif de refus est ouvert
  const [motif, setMotif] = useState('')
  const [envoi, setEnvoi] = useState(null)
  const [erreur, setErreur] = useState('')

  function charger() {
    return Promise.all([
      api.get('/cliniques/ma-clinique/admissions'),
      api.get('/cliniques/ma-clinique/specialites'),
    ])
      .then(([a, s]) => { setAdmissions(a.data); setSpecialites(s.data) })
      .catch((err) => setErreur(messageErreur(err)))
  }

  useEffect(() => {
    charger()
    const minuterie = setInterval(charger, 15000)
    return () => clearInterval(minuterie)
  }, [])

  const aTraiter = admissions?.filter((a) => a.statut === 'EN_ATTENTE') ?? []
  const traitees = admissions?.filter((a) => a.statut === 'ACCEPTEE' || a.statut === 'REFUSEE') ?? []

  useEffect(() => { onCompte?.(aTraiter.length) }, [aTraiter.length, onCompte])

  async function repondre(a, action) {
    setErreur('')
    setEnvoi(a.id)
    try {
      const corps = action === 'accepter' ? { specialiteId: Number(choix[a.id]) } : { motif }
      const { data } = await api.put(`/cliniques/ma-clinique/admissions/${a.id}/${action}`, corps)
      setAdmissions((liste) => liste.map((x) => (x.id === a.id ? data : x)))
      setRefus(null)
      setMotif('')
      if (action === 'accepter') { charger(); onChange?.() } // un lit en moins : le résumé se met à jour
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(null)
    }
  }

  return (
    <div className="ux-principal">
      <section className="ux-carte">
        <div className="ux-entete">
          <h2>À traiter</h2>
          {aTraiter.length > 0 && <span className="app-compteur">{aTraiter.length}</span>}
          <span className="ux-droite">La plus récente en premier</span>
        </div>
        {erreur && <div className="erreur" style={{ marginTop: 10 }}>{erreur}</div>}
        {admissions === null && !erreur && <p className="note">Chargement…</p>}
        {admissions && aTraiter.length === 0 && (
          <div className="ux-discret" style={{ marginTop: 8 }}>
            Rien à traiter. Les demandes arrivent quand un client réserve un ambulancier pour venir chez vous.
          </div>
        )}

        {aTraiter.map((a, i) => (
          <div key={a.id} className={`ux-demande${i === 0 ? ' nouvelle' : ''}`} style={{ display: 'block' }}>
            <div className="ux-ligne">
              {i === 0 && <span className="ux-nouvelle">Dernière arrivée</span>}
              <span>Reçue {quand(a.dateReception)}</span>
              <span className="ux-badge bleu">{TYPES[a.typeTransport] ?? a.typeTransport}</span>
            </div>
            <div className="ux-colonnes">
              <div>
                <div className="ux-discret">Patient</div>
                <div className="ux-nom">{a.nomClient ?? 'Patient'}</div>
                <div className="ux-discret">Depuis {a.adresseDepart}</div>
              </div>
              <div>
                <div className="ux-discret">Transport</div>
                <div style={{ fontWeight: 600, marginTop: 2 }}>{a.nomAmbulancier ?? 'Ambulancier réservé'}</div>
                <div className="ux-discret">Arrivée prévue {quand(a.dateSouhaitee)}</div>
              </div>
            </div>

            {refus === a.id ? (
              <div className="ux-actions">
                <label htmlFor={`motif-${a.id}`} className="ux-discret">Motif du refus</label>
                <input id={`motif-${a.id}`} placeholder="Facultatif" value={motif} maxLength={255} autoFocus
                       onChange={(e) => setMotif(e.target.value)} />
                <button type="button" className="petit secondaire" onClick={() => { setRefus(null); setMotif('') }}>Annuler</button>
                <button type="button" className="petit refuser" disabled={envoi === a.id} onClick={() => repondre(a, 'refuser')}>
                  Confirmer le refus
                </button>
              </div>
            ) : (
              <div className="ux-actions">
                <label htmlFor={`service-${a.id}`} className="ux-discret">Service</label>
                <select id={`service-${a.id}`} value={choix[a.id] ?? ''}
                        onChange={(e) => setChoix({ ...choix, [a.id]: e.target.value })}>
                  <option value="">Choisir le service…</option>
                  {specialites.map((s) => (
                    <option key={s.id} value={s.id} disabled={s.litsLibres === 0}>
                      {s.nom} ({s.litsLibres} lit{s.litsLibres > 1 ? 's' : ''} libre{s.litsLibres > 1 ? 's' : ''})
                    </option>
                  ))}
                </select>
                <button type="button" className="petit" disabled={!choix[a.id] || envoi === a.id}
                        onClick={() => repondre(a, 'accepter')}>
                  Accepter
                </button>
                <button type="button" className="petit refuser" onClick={() => { setRefus(a.id); setMotif('') }}>
                  Refuser…
                </button>
              </div>
            )}
          </div>
        ))}
      </section>

      <section className="ux-carte">
        <h2>Traitées</h2>
        <ListeRepliee elements={traitees} combien={5} vide="Aucune demande traitée pour l'instant." rendu={(a) => (
          <div key={a.id} className="ux-ligne-liste">
            <div className="haut">
              <span>
                <b>{a.nomClient ?? 'Patient'}</b>
                {a.statut === 'ACCEPTEE' ? ` · ${a.specialite}` : a.motifRefus ? ` · ${a.motifRefus}` : ''}
                {' · '}{quand(a.dateReponse)}
              </span>
              <span className={`ux-badge ${a.statut === 'ACCEPTEE' ? 'vert' : 'rouge'}`}>
                {a.statut === 'ACCEPTEE' ? 'Acceptée' : 'Refusée'}
              </span>
            </div>
          </div>
        )} />
      </section>
    </div>
  )
}
