import { useEffect, useState } from 'react'
import api, { messageErreur } from '../../api.js'
import { TYPES } from '../MesDemandes.jsx'

/** Ce que chaque type d'ambulance peut transporter (même règle que le backend, brief section 3). */
const COMPATIBLES = {
  ASSIS: 'Patients assis.',
  ALLONGE: 'Patients assis ou allongés.',
  MEDICALISE: 'Patients assis, allongés ou sous surveillance médicale.',
}

/**
 * Affiché quand l'ambulancier n'a pas encore d'ambulance (GET /ambulances/moi → 404).
 * Style des champs et du choix du type : maquette CliDemande ; bouton dans la barre blanche en bas.
 */
export default function EnregistrerAmbulance({ onEnregistree }) {
  const [immatriculation, setImmatriculation] = useState('')
  const [type, setType] = useState('ASSIS')
  const [erreur, setErreur] = useState('')
  const [envoi, setEnvoi] = useState(false)

  // l'immatriculation et le type donnés à l'inscription (vérifiés par l'administrateur) sont repris
  useEffect(() => {
    api.get('/users/me').then(({ data }) => {
      if (data.immatriculation) setImmatriculation(data.immatriculation)
      if (data.typeAmbulance) setType(data.typeAmbulance)
    }).catch(() => {})
  }, [])

  async function envoyer(e) {
    e.preventDefault()
    setErreur('')
    setEnvoi(true)
    try {
      const { data } = await api.post('/ambulances/moi', { immatriculation, type })
      onEnregistree(data)
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(false)
    }
  }

  return (
    <form onSubmit={envoyer} style={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
      <main className="contenu-ecran">
        <section className="bloc">
          <h2 className="bloc-titre">Votre ambulance</h2>
          <div className="texte-secondaire" style={{ marginTop: 6 }}>
            Enregistrez-la une fois. Vous pourrez ensuite vous déclarer disponible.
          </div>
        </section>

        <div className="champ">
          <label htmlFor="immatriculation">Immatriculation</label>
          <input id="immatriculation" value={immatriculation} placeholder="12345-A-6" required
                 onChange={(e) => setImmatriculation(e.target.value)} />
        </div>

        <div className="champ">
          <div className="libelle">Type d'ambulance</div>
          <div className="choix">
            {Object.entries(TYPES).map(([valeur, libelle]) => (
              <button key={valeur} type="button" className={type === valeur ? 'actif' : ''}
                      aria-pressed={type === valeur} onClick={() => setType(valeur)}>
                {libelle}
              </button>
            ))}
          </div>
          <div className="texte-discret" style={{ marginTop: 6 }}>{COMPATIBLES[type]}</div>
        </div>

        {erreur && <div className="message-erreur" role="alert">{erreur}</div>}
      </main>

      <div className="barre-bas">
        <button type="submit" className="bouton-principal" disabled={envoi}>
          {envoi ? 'Enregistrement…' : 'Enregistrer mon ambulance'}
        </button>
      </div>
    </form>
  )
}
