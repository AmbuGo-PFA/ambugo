import { useEffect, useState } from 'react'
import api, { messageErreur } from '../../api.js'
import { TYPES } from '../MesDemandes.jsx'

const STATUTS = {
  EN_ATTENTE: ['À traiter', 'statut-EN_ATTENTE_OFFRES'],
  ACCEPTEE: ['Acceptée', 'statut-TERMINEE'],
  REFUSEE: ['Refusée', 'statut-ANNULEE'],
}

function formaterDate(iso) {
  return iso ? new Date(iso).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' }) : ''
}

/**
 * AMB-37 : demandes d'admission de la clinique.
 * Une demande arrive quand le client a réservé un ambulancier pour venir ici.
 * Accepter prend un lit libre dans le service choisi ; refuser accepte un motif facultatif.
 * Rechargé toutes les 15 secondes.
 */
export default function Admissions({ onChange }) {
  const [admissions, setAdmissions] = useState(null)
  const [specialites, setSpecialites] = useState([])
  const [choix, setChoix] = useState({}) // service choisi pour chaque admission
  const [motifs, setMotifs] = useState({}) // motif de refus pour chaque admission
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

  async function repondre(a, action) {
    setErreur('')
    setEnvoi(a.id)
    try {
      const corps = action === 'accepter' ? { specialiteId: Number(choix[a.id]) } : { motif: motifs[a.id] ?? '' }
      const { data } = await api.put(`/cliniques/ma-clinique/admissions/${a.id}/${action}`, corps)
      setAdmissions((liste) => liste.map((x) => (x.id === a.id ? data : x)))
      // accepter a pris un lit : on recharge les lits libres
      if (action === 'accepter') { charger(); onChange?.() } // un lit en moins : le résumé se met à jour
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(null)
    }
  }

  const aTraiter = admissions?.filter((a) => a.statut === 'EN_ATTENTE') ?? []

  return (
    <section className="validation">
      <h2>Demandes reçues {aTraiter.length > 0 && <span className="app-compteur">{aTraiter.length} à traiter</span>}</h2>
      {erreur && <div className="erreur">{erreur}</div>}
      {admissions === null && !erreur && <p className="note">Chargement…</p>}
      {admissions?.length === 0 && (
        <p className="note">
          Aucune demande pour l'instant. Elles arrivent quand un client réserve un ambulancier pour venir chez vous.
        </p>
      )}

      {admissions?.map((a) => {
        const [libelle, classe] = STATUTS[a.statut] ?? [a.statut, '']
        return (
          <div key={a.id} className="admission">
            <div className="demande">
              <div>
                <div>Patient depuis <b>{a.adresseDepart}</b></div>
                <div className="note">
                  Arrivée prévue le {formaterDate(a.dateSouhaitee)} · {TYPES[a.typeTransport] ?? a.typeTransport}
                  <span className={`statut ${classe}`}>{libelle}</span>
                </div>
                {a.statut === 'ACCEPTEE' && <div className="note">Admis en {a.specialite} · le {formaterDate(a.dateReponse)}</div>}
                {a.statut === 'REFUSEE' && <div className="note">Refusée{a.motifRefus ? ` : ${a.motifRefus}` : ''}</div>}
              </div>
            </div>

            {a.statut === 'EN_ATTENTE' && (
              <div className="reponse-admission">
                <select value={choix[a.id] ?? ''} aria-label="Service qui reçoit le patient"
                        onChange={(e) => setChoix({ ...choix, [a.id]: e.target.value })}>
                  <option value="">Choisir le service…</option>
                  {specialites.map((s) => (
                    <option key={s.id} value={s.id} disabled={s.litsLibres === 0}>
                      {s.nom} ({s.litsLibres} lit{s.litsLibres > 1 ? 's' : ''} libre{s.litsLibres > 1 ? 's' : ''})
                    </option>
                  ))}
                </select>
                <button className="petit" disabled={!choix[a.id] || envoi === a.id}
                        onClick={() => repondre(a, 'accepter')}>
                  Accepter
                </button>
                <input placeholder="Motif du refus (facultatif)" value={motifs[a.id] ?? ''} maxLength={255}
                       onChange={(e) => setMotifs({ ...motifs, [a.id]: e.target.value })} />
                <button className="petit refuser" disabled={envoi === a.id} onClick={() => repondre(a, 'refuser')}>
                  Refuser
                </button>
              </div>
            )}
          </div>
        )
      })}
    </section>
  )
}
