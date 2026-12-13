import { useEffect, useState } from 'react'
import api, { messageErreur } from '../../api.js'
import { TYPES } from '../MesDemandes.jsx'

function formaterDate(iso) {
  return new Date(iso).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' })
}

/**
 * Demandes proches transmises à l'ambulancier (GET /ambulances/demandes-proches, AMB-28)
 * et envoi d'un prix libre (POST /offres, AMB-30). Rechargement toutes les 10 secondes.
 */
export default function DemandesProches({ onOffreEnvoyee }) {
  const [demandes, setDemandes] = useState(null)
  const [erreur, setErreur] = useState('')
  const [ouverte, setOuverte] = useState(null) // demande dont le formulaire de prix est ouvert
  const [prix, setPrix] = useState('')
  const [message, setMessage] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const [envoyees, setEnvoyees] = useState([]) // demandes pour lesquelles j'ai déjà proposé un prix

  useEffect(() => {
    let actif = true
    const charger = () =>
      api.get('/ambulances/demandes-proches')
        .then(({ data }) => { if (actif) { setDemandes(data); setErreur('') } })
        .catch((err) => { if (actif) setErreur(messageErreur(err)) })
    charger()
    const minuterie = setInterval(charger, 10000)
    return () => { actif = false; clearInterval(minuterie) }
  }, [])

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
      setEnvoyees((liste) => [...liste, demandeId])
      setOuverte(null)
      onOffreEnvoyee()
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(false)
    }
  }

  return (
    <section className="bloc">
      <h2 className="bloc-titre">Demandes proches</h2>
      {erreur && <div className="message-erreur" role="alert" style={{ marginTop: 10 }}>{erreur}</div>}
      {demandes === null && !erreur && <div className="texte-discret" style={{ marginTop: 8 }}>Chargement…</div>}
      {demandes?.length === 0 && (
        <div className="texte-discret" style={{ marginTop: 8 }}>
          Aucune demande pour l'instant. Restez disponible : les nouvelles demandes proches apparaîtront ici.
        </div>
      )}

      {demandes?.map((d) => (
        <div key={d.demandeId} className="carte-demande">
          <div className="ligne-titre">
            <span className="badge-ecran badge-bleu">{TYPES[d.typeTransport]}</span>
            <span className="texte-discret">à {d.distanceKm} km</span>
          </div>
          <div className="trajet">
            <div><span className="point depart" aria-hidden="true" />{d.adresseDepart}</div>
            <div><span className="point destination" aria-hidden="true" />{d.adresseDestination}</div>
          </div>
          <div className="texte-discret">Souhaitée le {formaterDate(d.dateSouhaitee)}</div>

          {envoyees.includes(d.demandeId) ? (
            <div className="message-info" style={{ marginTop: 10 }}>Prix envoyé. Le client a 3 minutes pour choisir.</div>
          ) : ouverte === d.demandeId ? (
            <form className="formulaire-prix" onSubmit={(e) => proposer(e, d.demandeId)}>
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
              <div className="ligne-boutons">
                <button type="button" className="bouton-petit secondaire" onClick={() => ouvrir(d.demandeId)}>Annuler</button>
                <button type="submit" className="bouton-petit" disabled={envoi}>{envoi ? 'Envoi…' : 'Envoyer mon prix'}</button>
              </div>
            </form>
          ) : (
            <button type="button" className="bouton-petit" style={{ marginTop: 10 }} onClick={() => ouvrir(d.demandeId)}>
              Proposer mon prix
            </button>
          )}
        </div>
      ))}
    </section>
  )
}
