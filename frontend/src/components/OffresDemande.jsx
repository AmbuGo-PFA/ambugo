import { useEffect, useState } from 'react'
import api, { messageErreur } from '../api.js'

const TRIS = { prix: 'Prix', note: 'Note', distance: 'Distance' }

/** Temps restant avant l'expiration d'une offre (elles sont valables 3 minutes). */
function tempsRestant(expireA, maintenant) {
  const secondes = Math.max(0, Math.floor((expireA - maintenant) / 1000))
  const m = Math.floor(secondes / 60)
  const s = String(secondes % 60).padStart(2, '0')
  return secondes === 0 ? 'expirée' : `encore ${m}:${s}`
}

/**
 * Offres reçues pour une demande (AMB-40, routes d'AMB-29 dans reservation-service).
 * La liste se recharge toutes les 10 secondes : de nouvelles offres arrivent, d'autres expirent.
 */
export default function OffresDemande({ demandeId, onReservee }) {
  const [tri, setTri] = useState('prix')
  const [offres, setOffres] = useState(null)
  const [erreur, setErreur] = useState('')
  const [maintenant, setMaintenant] = useState(Date.now())
  const [envoi, setEnvoi] = useState(null) // offre en cours de réservation

  useEffect(() => {
    let actif = true
    const charger = () =>
      api.get(`/offres/demande/${demandeId}`, { params: { tri } })
        .then(({ data }) => {
          if (!actif) return
          // fin de validité calculée à partir du temps restant donné par le serveur :
          // on ne compare jamais l'heure du serveur avec celle du PC (fuseaux différents)
          const recu = Date.now()
          setOffres(data.map((o) => ({ ...o, expireA: recu + o.secondesRestantes * 1000 })))
          setErreur('')
        })
        .catch((err) => { if (actif) setErreur(messageErreur(err)) })
    charger()
    const rechargement = setInterval(charger, 10000)
    const horloge = setInterval(() => setMaintenant(Date.now()), 1000)
    return () => { actif = false; clearInterval(rechargement); clearInterval(horloge) }
  }, [demandeId, tri])

  /** Le client choisit une offre : la réservation est créée (AMB-31), les autres offres sont refusées. */
  async function choisir(offre) {
    setEnvoi(offre.id)
    setErreur('')
    try {
      const { data } = await api.post('/reservations', { offreId: offre.id })
      onReservee?.(data)
    } catch (err) {
      setErreur(messageErreur(err)) // 409 : offre expirée ou demande déjà réservée
    } finally {
      setEnvoi(null)
    }
  }

  // on cache tout de suite une offre expirée, sans attendre le prochain rechargement
  const visibles = offres?.filter((o) => o.expireA > maintenant)

  return (
    <div className="offres">
      <div className="entete">
        <b>Offres reçues</b>
        <div className="tri" role="group" aria-label="Trier les offres">
          {Object.entries(TRIS).map(([valeur, libelle]) => (
            <button key={valeur} type="button" className={tri === valeur ? 'actif' : ''}
                    aria-pressed={tri === valeur} onClick={() => setTri(valeur)}>
              {libelle}
            </button>
          ))}
        </div>
      </div>

      {erreur && <div className="erreur">{erreur}</div>}
      {offres === null && !erreur && <p className="note">Chargement…</p>}
      {visibles?.length === 0 && (
        <p className="note">Pas encore d'offre. Les ambulanciers proches ont 3 minutes pour proposer leur prix.</p>
      )}

      {visibles?.map((o) => (
        <div key={o.id} className="offre">
          <div>
            <div><b>{o.nomAmbulancier}</b></div>
            <div className="note">
              {o.distanceKm != null && `${o.distanceKm.toFixed(1)} km · `}
              {o.noteMoyenne != null ? `★ ${o.noteMoyenne} (${o.nombreAvis} avis)` : 'Pas encore noté'}
              {' · '}{tempsRestant(o.expireA, maintenant)}
            </div>
            {o.message && <div className="note">« {o.message} »</div>}
          </div>
          <div className="prix-offre">
            <b>{Number(o.prix).toFixed(2)} MAD</b>
            <button className="petit" disabled={envoi !== null} onClick={() => choisir(o)}>
              {envoi === o.id ? 'Réservation…' : 'Choisir'}
            </button>
          </div>
        </div>
      ))}
    </div>
  )
}
