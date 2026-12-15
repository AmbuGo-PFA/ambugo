import { useEffect, useRef, useState } from 'react'
import api, { messageErreur } from '../../api.js'
import CartePosition from '../clinique/CartePosition.jsx'

const INTERVALLE_POSITION = 30000 // le backend attend une position toutes les 30 s

/**
 * Interrupteur « Disponible » (maquette AmbAccueil) et envoi de la position.
 * Position : GPS du navigateur ; si le navigateur refuse, l'ambulancier la place sur la carte.
 */
export default function Disponibilite({ ambulance, onChange }) {
  const [erreur, setErreur] = useState('')
  const [info, setInfo] = useState('')
  const [carteOuverte, setCarteOuverte] = useState(false)
  const [envoi, setEnvoi] = useState(false)
  const positionManuelle = useRef(null)

  async function envoyerPosition(point) {
    try {
      const { data } = await api.put('/ambulances/moi/position', point)
      onChange(data)
      setErreur('') // un ancien échec (service pas encore démarré, réseau) ne doit pas rester affiché
      setInfo('Position envoyée.')
    } catch (err) {
      setErreur(messageErreur(err))
    }
  }

  function positionDuNavigateur() {
    if (positionManuelle.current) {
      envoyerPosition(positionManuelle.current)
      return
    }
    if (!navigator.geolocation) {
      setCarteOuverte(true)
      setErreur('Votre navigateur ne donne pas la position : placez-vous sur la carte.')
      return
    }
    navigator.geolocation.getCurrentPosition(
      (p) => envoyerPosition({ lat: p.coords.latitude, lng: p.coords.longitude }),
      () => {
        // GPS refusé : on garde la dernière position connue (par exemple celle choisie sur la carte
        // avant un rechargement de la page), sinon l'ambulancier sort de la sélection après 10 min.
        if (ambulance.lat != null && ambulance.lng != null) {
          positionManuelle.current = { lat: ambulance.lat, lng: ambulance.lng }
          envoyerPosition(positionManuelle.current)
          return
        }
        setCarteOuverte(true)
        setErreur('Position refusée par le navigateur : placez-vous sur la carte.')
      },
      { enableHighAccuracy: true, timeout: 10000 },
    )
  }

  // tant que l'ambulancier est disponible : position tout de suite, puis toutes les 30 s
  useEffect(() => {
    if (!ambulance.disponible) return
    positionDuNavigateur()
    const minuterie = setInterval(positionDuNavigateur, INTERVALLE_POSITION)
    return () => clearInterval(minuterie)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [ambulance.disponible])

  async function basculer() {
    setErreur('')
    setInfo('')
    setEnvoi(true)
    try {
      const { data } = await api.put('/ambulances/moi/disponibilite', { disponible: !ambulance.disponible })
      onChange(data)
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(false)
    }
  }

  function clicCarte(point) {
    positionManuelle.current = point
    setErreur('')
    envoyerPosition(point)
  }

  return (
    <section className="bloc">
      <div className="ligne-titre">
        <div>
          <h2 className="bloc-titre">{ambulance.disponible ? 'Disponible' : 'Indisponible'}</h2>
          <div className="texte-discret">
            {ambulance.disponible
              ? 'Vous recevez les demandes proches.'
              : 'Activez pour recevoir les demandes proches.'}
          </div>
        </div>
        <button type="button" role="switch" aria-checked={ambulance.disponible} aria-label="Disponible"
                className={`interrupteur ${ambulance.disponible ? 'actif' : ''}`}
                disabled={envoi} onClick={basculer}>
          <span />
        </button>
      </div>

      {ambulance.disponible && (
        <div className="texte-discret" style={{ marginTop: 10 }}>
          {ambulance.lat != null
            ? `Position : ${ambulance.lat.toFixed(4)}, ${ambulance.lng.toFixed(4)}`
            : 'Position en cours d’envoi…'}
          {' · '}
          <button type="button" className="lien-bouton" onClick={() => setCarteOuverte((o) => !o)}>
            {carteOuverte ? 'Masquer la carte' : 'Corriger sur la carte'}
          </button>
        </div>
      )}

      {ambulance.disponible && carteOuverte && (
        <div style={{ marginTop: 10 }}>
          <CartePosition position={ambulance.lat != null ? { lat: ambulance.lat, lng: ambulance.lng } : null}
                         libelle="Moi" onClic={clicCarte} />
        </div>
      )}

      {erreur && <div className="message-erreur" role="alert" style={{ marginTop: 10 }}>{erreur}</div>}
      {info && !erreur && carteOuverte && <div className="message-info" style={{ marginTop: 10 }}>{info}</div>}
    </section>
  )
}
