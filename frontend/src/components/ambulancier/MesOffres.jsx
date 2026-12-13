import { useEffect, useState } from 'react'
import api, { messageErreur } from '../../api.js'

const STATUTS_OFFRE = {
  PROPOSEE: ['En attente du client', 'badge-bleu'],
  ACCEPTEE: ['Acceptée', 'badge-vert'],
  REFUSEE: ['Non retenue', 'badge-neutre'],
  EXPIREE: ['Expirée', 'badge-neutre'],
}

function formaterHeure(iso) {
  return new Date(iso).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' })
}

/** Offres envoyées par l'ambulancier (GET /offres/mes-offres). `rafraichir` change après chaque envoi. */
export default function MesOffres({ rafraichir }) {
  const [offres, setOffres] = useState(null)
  const [erreur, setErreur] = useState('')

  useEffect(() => {
    let actif = true
    const charger = () =>
      api.get('/offres/mes-offres')
        .then(({ data }) => { if (actif) { setOffres(data); setErreur('') } })
        .catch((err) => { if (actif) setErreur(messageErreur(err)) })
    charger()
    const minuterie = setInterval(charger, 15000)
    return () => { actif = false; clearInterval(minuterie) }
  }, [rafraichir])

  return (
    <section className="bloc">
      <h2 className="bloc-titre">Mes offres</h2>
      {erreur && <div className="message-erreur" role="alert" style={{ marginTop: 10 }}>{erreur}</div>}
      {offres === null && !erreur && <div className="texte-discret" style={{ marginTop: 8 }}>Chargement…</div>}
      {offres?.length === 0 && <div className="texte-discret" style={{ marginTop: 8 }}>Vous n'avez encore envoyé aucun prix.</div>}
      {offres?.map((o) => {
        const [libelle, couleur] = STATUTS_OFFRE[o.statut] ?? [o.statut, 'badge-neutre']
        return (
          <div key={o.id} className="ligne-offre">
            <div>
              <div><b>{Number(o.prix).toFixed(2)} MAD</b> · demande n° {o.demandeId}</div>
              <div className="texte-discret">Envoyée le {formaterHeure(o.dateCreation)}</div>
            </div>
            <span className={`badge-ecran ${couleur}`}>{libelle}</span>
          </div>
        )
      })}
    </section>
  )
}
