import { useEffect, useRef, useState } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { useAuth } from 'react-oidc-context'
import Logo from '../components/Logo.jsx'

/** Moment de la vidéo où la caméra est entrée dans l'ambulance : on passe à la connexion. */
const ENTREE_MS = 7000
/** Durée de l'ouverture en cercle avant de partir vers Keycloak. */
const OUVERTURE_MS = 1300

/**
 * Page d'entrée animée (AMB-50, maquette « Entrée animée · bleu et rouge »).
 * - avant le clic : la vidéo de l'ambulance en boucle douce, le texte par-dessus ;
 * - au clic sur ENTRER, sur l'ambulance ou sur « Se connecter » : la vidéo joue,
 *   le texte s'efface élément par élément (de 1 s à 3,8 s) ;
 * - à 7 s : ouverture en cercle sur un écran clair, puis connexion Keycloak.
 * Si l'utilisateur préfère moins d'animations, on va directement à la connexion.
 */
export default function Accueil() {
  const auth = useAuth()
  const video = useRef(null)
  const minuteries = useRef([])
  const [phase, setPhase] = useState('attente') // attente → lecture → ouverture
  const [erreur, setErreur] = useState(false) // Keycloak injoignable

  useEffect(() => () => minuteries.current.forEach(clearTimeout), [])

  if (auth.isAuthenticated) return <Navigate to="/espace" replace />

  function connexion() {
    setErreur(false)
    // Keycloak injoignable (VM éteinte, IP non autorisée…) : on le dit au lieu de rester bloqué
    const delai = setTimeout(() => setErreur(true), 8000)
    minuteries.current.push(delai)
    auth.signinRedirect().catch(() => { clearTimeout(delai); setErreur(true) })
  }

  function ouvrir() {
    setPhase('ouverture')
    minuteries.current.push(setTimeout(connexion, OUVERTURE_MS))
  }

  function entrer(e) {
    e?.preventDefault()
    if (phase !== 'attente' || auth.isLoading) return
    let reduit = false
    try { reduit = window.matchMedia('(prefers-reduced-motion: reduce)').matches } catch { /* ancien navigateur */ }
    if (reduit) { connexion(); return }

    setPhase('lecture')
    const v = video.current
    let lancee = false
    if (v) {
      try {
        v.currentTime = 0
        const p = v.play()
        lancee = true
        p?.catch?.(() => ouvrir()) // lecture refusée par le navigateur : on n'attend pas
      } catch { lancee = false }
    }
    minuteries.current.push(setTimeout(ouvrir, lancee ? ENTREE_MS : 300))
  }

  const classe = phase === 'attente' ? '' : phase === 'lecture' ? 'go' : 'go ouverture'

  return (
    <div className={`entree ${classe}`}>
      <video ref={video} className="entree-video" src="/videos/ambulance.mp4" poster="/videos/ambulance-poster.jpg"
             muted playsInline preload="auto" onEnded={ouvrir} aria-hidden="true"
             disablePictureInPicture disableRemotePlayback />
      <video className="entree-video entree-boucle" src="/videos/ambulance-boucle.mp4" poster="/videos/ambulance-poster.jpg"
             autoPlay loop muted playsInline aria-hidden="true"
             disablePictureInPicture disableRemotePlayback />
      <button type="button" className="entree-cible" onClick={entrer} aria-label="Ouvrir les portes de l'ambulance et entrer" />
      <div className="entree-voile" aria-hidden="true" />
      <div className="entree-txt d1 entree-bande" aria-hidden="true" />

      <header className="entree-txt d1 entree-haut">
        <Logo taille={40} clair />
        <nav aria-label="Compte">
          <a href="/" onClick={entrer}>Se connecter</a>
          <Link className="entree-compte" to="/inscription">Créer un compte</Link>
        </nav>
      </header>

      <div className="entree-bloc">
        <span className="entree-txt d2 entree-badge">TRANSPORT MÉDICAL NON URGENT</span>
        <h1 className="entree-txt d3">Votre ambulance privée, réservée en quelques minutes.</h1>
        <p className="entree-txt d4">
          Les ambulanciers proches vous envoient leur prix. Vous choisissez, puis vous suivez chaque étape jusqu'à la clinique.
        </p>
        <div className="entree-actions">
          <button type="button" className="entree-txt d5 entree-bouton" onClick={entrer} disabled={auth.isLoading}>
            ENTRER →
          </button>
          <span className="entree-txt d5">ou cliquez sur l'ambulance</span>
        </div>
      </div>

      <div className="entree-txt d6 entree-urgence" role="note">
        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="#FF8A80" strokeWidth="2"
             strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <path d="M12 9v4M12 17h.01" />
          <path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z" />
        </svg>
        <span>
          <strong>Urgence vitale ?</strong> AmbuGo ne la traite pas. Appelez le <strong>141</strong> (SAMU)
          ou le <strong>15</strong> (Protection civile).
        </span>
      </div>
      <span className="entree-txt d6 entree-pied">Projet de fin d'année · EMSI</span>

      {/* fin de l'animation : on « traverse » l'ambulance vers la connexion */}
      {phase === 'ouverture' && (
        <div className="entree-revele" role="status">
          <Logo taille={52} />
          {erreur ? (
            <>
              <p className="entree-erreur">Impossible de joindre le serveur de connexion.</p>
              <button type="button" onClick={connexion}>Réessayer</button>
            </>
          ) : (
            <p>Connexion sécurisée…</p>
          )}
        </div>
      )}
    </div>
  )
}
