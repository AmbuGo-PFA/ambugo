import { useEffect, useState } from 'react'
import api, { messageErreur } from '../api.js'
import { quand } from './ux.jsx'

const LIBELLES = { AMBULANCIER: 'Ambulancier', GESTIONNAIRE_CLINIQUE: 'Clinique' }

/** Liste des ambulanciers et cliniques en attente, pour l'administrateur. */
export default function ValidationComptes({ onChange }) {
  const [comptes, setComptes] = useState([])
  const [erreur, setErreur] = useState('')

  function charger() {
    api.get('/users/admin/en-attente')
      .then(({ data }) => setComptes(data))
      .catch((err) => setErreur(messageErreur(err)))
  }

  useEffect(charger, [])

  async function decider(id, action) {
    setErreur('')
    try {
      await api.put(`/users/admin/${id}/${action}`)
      setComptes((liste) => liste.filter((c) => c.id !== id))
      onChange?.() // le compteur de l'onglet se met à jour
    } catch (err) {
      setErreur(messageErreur(err))
    }
  }

  return (
    <section className="validation">
      <h2>Comptes à valider</h2>
      {erreur && <div className="erreur">{erreur}</div>}
      {comptes.length === 0 && <p className="note">Aucun compte en attente.</p>}
      {comptes.map((c) => (
        <div key={c.id} className="compte">
          <div>
            <b>{c.prenom} {c.nom}</b> <span className="badge">{LIBELLES[c.role]}</span>
            <div className="note">
              {c.email}{c.telephone ? ` · ${c.telephone}` : ''}{c.matricule ? ` · matricule ${c.matricule}` : ''}
              {c.dateCreation ? ` · inscrit ${quand(c.dateCreation)}` : ''}
            </div>
          </div>
          <div className="actions">
            <button className="petit" onClick={() => decider(c.id, 'valider')}>Valider</button>
            <button className="petit refuser" onClick={() => decider(c.id, 'refuser')}>Refuser</button>
          </div>
        </div>
      ))}
    </section>
  )
}
