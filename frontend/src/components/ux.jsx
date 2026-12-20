import { useEffect, useState } from 'react'
import api, { messageErreur } from '../api.js'

/**
 * Petits outils partagés par les espaces ambulancier, client, clinique et admin.
 */

/** Charge `url` tout de suite puis toutes les `ms` millisecondes. Renvoie [données, erreur, recharger]. */
export function useChargement(url, ms = 15000, actif = true) {
  const [donnees, setDonnees] = useState(null)
  const [erreur, setErreur] = useState('')
  const [tour, setTour] = useState(0)

  useEffect(() => {
    if (!actif || !url) return undefined
    let vivant = true
    const charger = () =>
      api.get(url)
        .then(({ data }) => { if (vivant) { setDonnees(data); setErreur('') } })
        .catch((err) => { if (vivant) setErreur(messageErreur(err)) })
    charger()
    const minuterie = setInterval(charger, ms)
    return () => { vivant = false; clearInterval(minuterie) }
  }, [url, ms, actif, tour])

  return [donnees, erreur, () => setTour((n) => n + 1)]
}

/**
 * Nom et téléphone des utilisateurs (GET /users/contacts?ids=…), par identifiant Keycloak.
 * Renvoie un objet { [keycloakId]: { prenom, nom, telephone } }.
 */
export function useContacts(ids) {
  const cle = [...new Set(ids.filter(Boolean))].sort().join(',')
  const [contacts, setContacts] = useState({})

  useEffect(() => {
    if (!cle) return
    api.get('/users/contacts', { params: { ids: cle } })
      .then(({ data }) => setContacts(Object.fromEntries(data.map((c) => [c.keycloakId, c]))))
      .catch(() => setContacts({})) // le téléphone est un plus : on n'affiche pas d'erreur
  }, [cle])

  return contacts
}

/** « il y a 2 min » à partir d'un nombre de secondes donné par le serveur. */
export function ilYa(secondes) {
  if (secondes == null) return ''
  if (secondes < 60) return "à l'instant"
  const minutes = Math.floor(secondes / 60)
  if (minutes < 60) return `il y a ${minutes} min`
  return `il y a ${Math.floor(minutes / 60)} h`
}

/** « 15:42 » aujourd'hui, « hier 18:10 », sinon « 18 déc. 09:30 ». */
export function quand(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  const heure = d.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })
  const aujourdhui = new Date()
  const hier = new Date(); hier.setDate(hier.getDate() - 1)
  if (d.toDateString() === aujourdhui.toDateString()) return `aujourd'hui ${heure}`
  if (d.toDateString() === hier.toDateString()) return `hier ${heure}`
  return `${d.toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' })} ${heure}`
}

export function mad(prix) {
  return prix == null ? '—' : `${Number(prix).toFixed(2).replace('.', ',')} MAD`
}

/** Les étapes d'une mission, côte à côte (CONFIRMEE → TERMINEE), avec l'heure de chaque étape passée. */
export const ETAPES_MISSION = [
  ['CONFIRMEE', 'Confirmée'],
  ['EN_ROUTE', 'En route'],
  ['PRIS_EN_CHARGE', 'Pris en charge'],
  ['ARRIVE', 'Arrivé'],
  ['TERMINEE', 'Terminée'],
]

export function EtapesLigne({ reservation }) {
  const dates = Object.fromEntries((reservation.etapes ?? []).map((e) => [e.statut, e.date]))
  const position = ETAPES_MISSION.findIndex(([s]) => s === reservation.statut)
  return (
    <ol className="ux-etapes" aria-label="Étapes du transport">
      {ETAPES_MISSION.map(([statut, libelle], i) => {
        const classe = i < position || reservation.statut === 'TERMINEE' ? 'faite' : i === position ? 'actuelle' : ''
        const heure = dates[statut]
          ? new Date(dates[statut]).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' }) : ''
        return (
          <li key={statut} className={classe} aria-current={i === position ? 'step' : undefined}>
            {classe === 'faite' && '✓ '}{libelle}{heure && classe === 'faite' ? ` ${heure}` : ''}
          </li>
        )
      })}
    </ol>
  )
}

/** Une liste qui montre les `combien` premiers éléments, puis « Voir tout (n) ». */
export function ListeRepliee({ elements, combien = 3, vide, rendu }) {
  const [tout, setTout] = useState(false)
  if (!elements || elements.length === 0) return <div className="ux-discret" style={{ marginTop: 10 }}>{vide}</div>
  const visibles = tout ? elements : elements.slice(0, combien)
  return (
    <>
      {visibles.map(rendu)}
      {elements.length > combien && (
        <button type="button" className="ux-lien" onClick={() => setTout(!tout)}>
          {tout ? 'Réduire' : `Voir tout (${elements.length})`}
        </button>
      )}
    </>
  )
}
