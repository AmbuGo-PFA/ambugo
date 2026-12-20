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
import { Historique, MissionEnCours } from '../../components/ambulancier/MesMissions.jsx'
import { useChargement, useContacts } from '../../components/ux.jsx'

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
  // missions et offres chargées ici : plusieurs blocs de la page les utilisent
  const pret = estAmbulancier && !!ambulance
  const [missions, , rechargerMissions] = useChargement('/reservations/missions', 10000, pret)
  const [offres, , rechargerOffres] = useChargement('/offres/mes-offres', 10000, pret)
  const [offresRecuesA, setOffresRecuesA] = useState(Date.now())
  useEffect(() => { setOffresRecuesA(Date.now()) }, [offres])
  const enCours = (missions ?? []).filter((m) => m.statut !== 'TERMINEE' && m.statut !== 'ANNULEE')
  const contacts = useContacts(enCours.map((m) => m.clientId))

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
            {enCours.length > 0
              ? 'Vous avez une mission en cours : faites-la avancer étape par étape.'
              : 'Restez disponible pour recevoir les demandes proches et proposer votre prix.'}
          </TitrePage>
          <div className="ecran ecran-large ux-ecran">
            <div className="ux-page">
              <div className="ux-principal">
                {enCours.map((m) => (
                  <MissionEnCours key={m.id} mission={m} contact={contacts[m.clientId]} onChange={rechargerMissions} />
                ))}
                {ambulance.disponible ? (
                  <DemandesProches offres={offres} onOffreEnvoyee={rechargerOffres} />
                ) : (
                  <section className="ux-carte">
                    <h2>Demandes proches</h2>
                    <div className="ux-discret" style={{ marginTop: 8 }}>
                      Passez « Disponible » pour recevoir les demandes des clients autour de vous.
                    </div>
                  </section>
                )}
              </div>
              <div className="ux-cote">
                {/* AMB-39 : disponibilité et position */}
                <Disponibilite ambulance={ambulance} onChange={setAmbulance} />
                <MesOffres offres={offres} recueA={offresRecuesA} />
                <Historique missions={missions} offres={offres} />
              </div>
            </div>
          </div>
        </>
      )}
    </AppLayout>
  )
}
