import { useEffect, useState } from 'react'
import { mad } from '../ux.jsx'

function compteARebours(secondes) {
  const s = Math.max(0, secondes)
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`
}

/**
 * Les offres de l'ambulancier qui attendent la réponse du client, avec le temps restant.
 * Les offres expirées ou non retenues vont dans l'historique.
 * offres : la liste de GET /offres/mes-offres (chargée par la page) ; recueA : quand elle a été reçue.
 */
export default function MesOffres({ offres, recueA }) {
  const [maintenant, setMaintenant] = useState(Date.now())
  useEffect(() => {
    const horloge = setInterval(() => setMaintenant(Date.now()), 1000)
    return () => clearInterval(horloge)
  }, [])

  const enAttente = (offres ?? [])
    .map((o) => ({ ...o, reste: o.secondesRestantes - Math.floor((maintenant - recueA) / 1000) }))
    .filter((o) => o.statut === 'PROPOSEE' && o.reste > 0)

  return (
    <section className="ux-carte">
      <h2>Mes offres en attente</h2>
      {offres === null && <div className="ux-discret" style={{ marginTop: 8 }}>Chargement…</div>}
      {offres && enAttente.length === 0 && (
        <div className="ux-discret" style={{ marginTop: 8 }}>Aucune offre en attente du client.</div>
      )}
      {enAttente.map((o) => (
        <div key={o.id} className="ux-ligne-liste">
          <div className="haut">
            <b>{mad(o.prix)}</b>
            <span className="ux-badge jaune" aria-label="Temps restant">{compteARebours(o.reste)}</span>
          </div>
          <div className="ux-discret">
            {o.nomClient ?? `Demande n° ${o.demandeId}`}
            {o.adresseDepart ? ` · ${o.adresseDepart} → ${o.adresseDestination}` : ''}
          </div>
        </div>
      ))}
    </section>
  )
}
