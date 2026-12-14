import { useEffect, useState } from 'react'
import { useAuth } from 'react-oidc-context'
import api, { messageErreur } from '../../api.js'
import { rolesDuToken } from '../../auth/oidcConfig.js'
import { TYPES } from '../../components/MesDemandes.jsx'
import AppLayout, { TitrePage } from '../../components/AppLayout.jsx'
import EnregistrerAmbulance from '../../components/ambulancier/EnregistrerAmbulance.jsx'
import Disponibilite from '../../components/ambulancier/Disponibilite.jsx'
import DemandesProches from '../../components/ambulancier/DemandesProches.jsx'
import MesOffres from '../../components/ambulancier/MesOffres.jsx'
import MesMissions from '../../components/ambulancier/MesMissions.jsx'

/**
 * Espace de l'ambulancier, mise en page des maquettes AMB-50 (barre du haut + page pleine largeur).
 * Sans ambulance enregistrée (404), on affiche le formulaire d'enregistrement.
 */
export default function AccueilAmbulancier() {
  const auth = useAuth()
  const estAmbulancier = rolesDuToken(auth.user).includes('AMBULANCIER')
  const prenom = auth.user?.profile?.given_name || ''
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

  const sousTitre = ambulance ? `${ambulance.immatriculation} · ${TYPES[ambulance.type]}` : undefined

  return (
    <AppLayout espace="Ambulancier" sousTitre={sousTitre}>
      {!estAmbulancier ? (
        <div className="erreur">Cette page est réservée aux ambulanciers.</div>
      ) : erreur ? (
        <div className="erreur">{erreur}</div>
      ) : ambulance === undefined ? (
        <p className="note">Chargement…</p>
      ) : ambulance === null ? (
        <>
          <TitrePage titre={`Bonjour ${prenom}`}>Enregistrez votre ambulance pour recevoir des demandes.</TitrePage>
          <div className="ecran ecran-large"><EnregistrerAmbulance onEnregistree={setAmbulance} /></div>
        </>
      ) : (
        <>
          <TitrePage titre={`Bonjour ${prenom}`}>
            Restez disponible pour recevoir les demandes proches et proposer votre prix.
          </TitrePage>
          <div className="ecran ecran-large">
            <div className="amb-colonne">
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
              {/* AMB-39 : disponibilité et position */}
              <Disponibilite ambulance={ambulance} onChange={setAmbulance} />
            </div>
            <div className="amb-colonne">
              {ambulance.disponible ? (
                <DemandesProches onOffreEnvoyee={() => setOffresEnvoyees((n) => n + 1)} />
              ) : (
                <section className="bloc">
                  <h2 className="bloc-titre">Demandes proches</h2>
                  <div className="texte-discret" style={{ marginTop: 8 }}>
                    Passez « Disponible » pour recevoir les demandes des clients autour de vous.
                  </div>
                </section>
              )}
            </div>
            <div className="amb-colonne"><MesMissions /></div>
            <div className="amb-colonne"><MesOffres rafraichir={offresEnvoyees} /></div>
          </div>
        </>
      )}
    </AppLayout>
  )
}
