import { useEffect, useState } from 'react'
import api from '../api.js'

/**
 * AMB-37 : le client voit la réponse de la clinique de destination.
 * 404 = pas encore de demande d'admission (le message Kafka n'est pas encore arrivé).
 * Rechargé toutes les 15 secondes tant que la clinique n'a pas répondu.
 */
export default function ReponseClinique({ demandeId }) {
  const [admission, setAdmission] = useState(null)

  useEffect(() => {
    let actif = true
    let minuterie
    const charger = () =>
      api.get(`/cliniques/admissions/demande/${demandeId}`)
        .then(({ data }) => {
          if (!actif) return
          setAdmission(data)
          if (data.statut !== 'EN_ATTENTE') clearInterval(minuterie)
        })
        .catch(() => {}) // 404 : la clinique n'a pas encore reçu la demande
    charger()
    minuterie = setInterval(charger, 15000)
    return () => { actif = false; clearInterval(minuterie) }
  }, [demandeId])

  if (!admission) return <div className="note">Clinique : demande d'admission en cours d'envoi…</div>
  if (admission.statut === 'ACCEPTEE') {
    return <div className="reponse-clinique acceptee">{admission.nomClinique} vous attend en {admission.specialite}.</div>
  }
  if (admission.statut === 'REFUSEE') {
    return (
      <div className="reponse-clinique refusee">
        {admission.nomClinique} a refusé l'admission{admission.motifRefus ? ` : ${admission.motifRefus}` : ''}.
      </div>
    )
  }
  return <div className="note">{admission.nomClinique} n'a pas encore répondu à votre demande d'admission.</div>
}
