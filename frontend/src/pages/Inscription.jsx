import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from 'react-oidc-context'
import api, { messageErreur } from '../api.js'
import Logo from '../components/Logo.jsx'

const ROLES = [
  { valeur: 'CLIENT', libelle: 'Client' },
  { valeur: 'AMBULANCIER', libelle: 'Ambulancier' },
  { valeur: 'GESTIONNAIRE_CLINIQUE', libelle: 'Clinique' },
]

const VIDE = { nom: '', prenom: '', email: '', telephone: '', motDePasse: '', matricule: '' }

/** Panneau bleu nuit de gauche, commun avec la maquette « Connexion · bleu et rouge ». */
function PanneauMarque() {
  return (
    <section className="panneau-marque" aria-label="Présentation d'AmbuGo">
      <Link to="/" style={{ textDecoration: 'none' }}><Logo taille={40} clair /></Link>
      <div style={{ maxWidth: 480 }}>
        <span className="badge-rouge">Transport médical non urgent</span>
        <h1>La bonne ambulance privée, au bon prix, au bon moment.</h1>
        <p>Recevez les prix des ambulanciers proches, réservez en quelques minutes et suivez chaque étape jusqu'à la clinique.</p>
        <div className="atouts">
          <div><b>Prix affiché</b>avant de réserver</div>
          <div><b>Suivi</b>étape par étape</div>
          <div><b>Cliniques</b>lits libres en direct</div>
        </div>
      </div>
      <div className="urgence" style={{ maxWidth: 480 }}>
        <b>Urgence vitale ?</b> AmbuGo ne la traite pas. Appelez le <b>141</b> (SAMU) ou le <b>15</b> (Protection civile).
      </div>
    </section>
  )
}

export default function Inscription() {
  const auth = useAuth()
  const [role, setRole] = useState('CLIENT')
  const [form, setForm] = useState(VIDE)
  const [erreur, setErreur] = useState('')
  const [chargement, setChargement] = useState(false)
  const [cree, setCree] = useState(null)

  const changer = (champ) => (e) => setForm({ ...form, [champ]: e.target.value })

  async function envoyer(e) {
    e.preventDefault()
    setErreur('')
    setChargement(true)
    try {
      const { data } = await api.post('/users/inscription', { ...form, role })
      setCree(data)
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setChargement(false)
    }
  }

  return (
    <div className="deux-panneaux">
      <PanneauMarque />
      <main className="panneau-formulaire">
        {cree ? (
          <div className="carte">
            <h2>Compte créé</h2>
            <div className="info">
              {cree.statut === 'ACTIF'
                ? 'Votre compte est créé. Vous pouvez vous connecter.'
                : "Votre compte est créé. Il sera actif dès qu'un administrateur l'aura validé."}
            </div>
            {cree.statut === 'ACTIF' && (
              <button onClick={() => auth.signinRedirect({ login_hint: cree.email })}>Se connecter</button>
            )}
            <Link className="bouton-secondaire" to="/">Retour à l'accueil</Link>
          </div>
        ) : (
          <form className="carte" onSubmit={envoyer}>
            <h2>Créer un compte</h2>
            <p className="sous-titre">Vous êtes…</p>

            <div className="choix-role">
              {ROLES.map((r) => (
                <button key={r.valeur} type="button"
                  className={role === r.valeur ? 'actif' : ''}
                  onClick={() => setRole(r.valeur)}>
                  {r.libelle}
                </button>
              ))}
            </div>

            {erreur && <div className="erreur">{erreur}</div>}

            <div className="ligne">
              <div>
                <label htmlFor="nom">Nom</label>
                <input id="nom" value={form.nom} onChange={changer('nom')} required />
              </div>
              <div>
                <label htmlFor="prenom">Prénom</label>
                <input id="prenom" value={form.prenom} onChange={changer('prenom')} required />
              </div>
            </div>

            <label htmlFor="email">Adresse email</label>
            <input id="email" type="email" value={form.email} onChange={changer('email')} placeholder="nom@exemple.ma" required />

            <label htmlFor="telephone">Téléphone</label>
            <input id="telephone" value={form.telephone} onChange={changer('telephone')} placeholder="06…" />

            {role === 'AMBULANCIER' && (
              <>
                <label htmlFor="matricule">Matricule (agrément)</label>
                <input id="matricule" value={form.matricule} onChange={changer('matricule')} required />
              </>
            )}

            <label htmlFor="motDePasse">Mot de passe</label>
            <input id="motDePasse" type="password" value={form.motDePasse} onChange={changer('motDePasse')} minLength={8} required />

            {role !== 'CLIENT' && (
              <p className="note">Votre compte sera vérifié par un administrateur avant activation.</p>
            )}

            <button type="submit" disabled={chargement}>
              {chargement ? 'Création…' : "S'inscrire"}
            </button>

            <p className="lien">
              Déjà un compte ? <a href="#" onClick={(e) => { e.preventDefault(); auth.signinRedirect() }}>Se connecter</a>
            </p>
          </form>
        )}
      </main>
    </div>
  )
}
