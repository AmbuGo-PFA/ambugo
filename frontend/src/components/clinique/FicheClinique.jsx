import { useState } from 'react'
import api, { messageErreur } from '../../api.js'
import CartePosition from './CartePosition.jsx'

/**
 * Création (POST) ou modification (PUT) de la fiche de la clinique : /api/cliniques/ma-clinique.
 * La position se choisit par un clic sur la carte.
 */
export default function FicheClinique({ clinique, onEnregistree }) {
  const [form, setForm] = useState({
    nom: clinique?.nom ?? '',
    telephone: clinique?.telephone ?? '',
    adresse: clinique?.adresse ?? '',
  })
  const [position, setPosition] = useState(clinique ? { lat: clinique.lat, lng: clinique.lng } : null)
  const [erreur, setErreur] = useState('')
  const [info, setInfo] = useState('')
  const [envoi, setEnvoi] = useState(false)

  const changer = (champ) => (e) => setForm((f) => ({ ...f, [champ]: e.target.value }))

  async function envoyer(e) {
    e.preventDefault()
    setErreur('')
    setInfo('')
    if (!position) {
      setErreur('Cliquez sur la carte pour placer votre clinique')
      return
    }
    setEnvoi(true)
    try {
      const corps = { ...form, lat: position.lat, lng: position.lng }
      const { data } = clinique
        ? await api.put('/cliniques/ma-clinique', corps)
        : await api.post('/cliniques/ma-clinique', corps)
      if (clinique) setInfo('Fiche enregistrée.')
      onEnregistree(data)
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(false)
    }
  }

  return (
    <div className="grille-demande">
      <form onSubmit={envoyer} className="formulaire">
        <label htmlFor="nom">Nom de la clinique</label>
        <input id="nom" value={form.nom} onChange={changer('nom')} maxLength={150} required />

        <label htmlFor="telephone">Téléphone</label>
        <input id="telephone" type="tel" value={form.telephone} onChange={changer('telephone')}
               placeholder="05 22 00 00 00" maxLength={30} />

        <label htmlFor="adresse">Adresse</label>
        <input id="adresse" value={form.adresse} onChange={changer('adresse')} maxLength={255} required />

        {erreur && <div className="erreur">{erreur}</div>}
        {info && <div className="info">{info}</div>}

        <button type="submit" disabled={envoi}>
          {envoi ? 'Enregistrement…' : clinique ? 'Enregistrer' : 'Créer ma clinique'}
        </button>
      </form>

      <div>
        <p className="note">
          Cliquez sur la carte pour placer votre clinique. La position sert à proposer les cliniques proches.
        </p>
        <CartePosition position={position} libelle={form.nom} onClic={setPosition} />
      </div>
    </div>
  )
}
