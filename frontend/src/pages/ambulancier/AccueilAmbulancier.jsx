import { useEffect, useState } from 'react'
import { useAuth } from 'react-oidc-context'
import api, { messageErreur } from '../../api.js'
import { rolesDuToken } from '../../auth/oidcConfig.js'
import { TYPES } from '../../components/MesDemandes.jsx'
import EnteteAmbulancier from '../../components/ambulancier/EnteteAmbulancier.jsx'
import EnregistrerAmbulance from '../../components/ambulancier/EnregistrerAmbulance.jsx'
import Disponibilite from '../../components/ambulancier/Disponibilite.jsx'
import DemandesProches from '../../components/ambulancier/DemandesProches.jsx'
import MesOffres from '../../components/ambulancier/MesOffres.jsx'
import MesMissions from '../../components/ambulancier/MesMissions.jsx'

/**
 * Accueil de l'ambulancier.
 * Sans ambulance enregistrée (404), on affiche le formulaire d'enregistrement.
 */
export default function AccueilAmbulancier() {
  const auth = useAuth()
  const estAmbulancier = rolesDuToken(auth.user).includes('AMBULANCIER')
  // undefined = chargement, null = pas encore d'ambulance
  const [ambulance, setAmbulance] = useState(undefined)
  const [erreur, setErreur] = useState('')
  const [offresEnvoyees, setOffresEnvoyees] = useState(0) // recharge « Mes offres » après un envoi

  useEffect(() => {
    if (!estAmbulancier) return
    api.get('/ambulances/moi')
      .then(({ data }) => setAmbulance(data))
      .catch((err) => {
        if (err.response?.status === 404) setAmbulance(null)
        else setErreur(messageErreur(err))
      })
  }, [estAmbulancier])

  return (
    <div className="ecran">
      <EnteteAmbulancier ambulance={ambulance} />

      {!estAmbulancier ? (
        <main className="contenu-ecran">
          <div className="message-erreur">Cette page est réservée aux ambulanciers.</div>
        </main>
      ) : erreur ? (
        <main className="contenu-ecran"><div className="message-erreur">{erreur}</div></main>
      ) : ambulance === undefined ? (
        <main className="contenu-ecran"><div className="texte-discret">Chargement…</div></main>
      ) : ambulance === null ? (
        <EnregistrerAmbulance onEnregistree={setAmbulance} />
      ) : (
        <main className="contenu-ecran">
          <section className="bloc">
            <h2 className="bloc-titre">Votre ambulance</h2>
            <div style={{ height: 10 }} />
            <div className="ligne-info"><span>Immatriculation</span><span>{ambulance.immatriculation}</span></div>
            <div className="ligne-info"><span>Type</span><span>{TYPES[ambulance.type]}</span></div>
            <div className="ligne-info">
              <span>État</span>
              <span>
                <span className={`badge-ecran ${ambulance.disponible ? 'badge-vert' : 'badge-neutre'}`}>
                  {ambulance.disponible ? 'Disponible' : 'Indisponible'}
                </span>
              </span>
            </div>
          </section>

          {/* AMB-39 : disponibilité, demandes proches et offres envoyées */}
          <Disponibilite ambulance={ambulance} onChange={setAmbulance} />
          {ambulance.disponible && <DemandesProches onOffreEnvoyee={() => setOffresEnvoyees((n) => n + 1)} />}
          <MesMissions />
          <MesOffres rafraichir={offresEnvoyees} />
        </main>
      )}
    </div>
  )
}
