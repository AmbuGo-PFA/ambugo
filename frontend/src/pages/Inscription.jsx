import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from 'react-oidc-context'
import api, { messageErreur } from '../api.js'
import Logo from '../components/Logo.jsx'
import '../documents.css'

const ROLES = [
  { valeur: 'CLIENT', libelle: 'Client' },
  { valeur: 'AMBULANCIER', libelle: 'Ambulancier' },
  { valeur: 'GESTIONNAIRE_CLINIQUE', libelle: 'Clinique' },
]

const VIDE = { nom: '', prenom: '', email: '', telephone: '', motDePasse: '', matricule: '' }
const AMBULANCE_VIDE = { immatriculation: '', typeAmbulance: 'ASSIS', dateExpirationAssurance: '' }

/** Pièces de l'ambulancier : le nom de la partie attendue par le backend, et si elle est obligatoire. */
const PIECES = [
  { cle: 'photoAmbulance', libelle: "Photo de l'ambulance", aide: 'La plaque doit être lisible.', obligatoire: true, photo: true },
  { cle: 'carteGrise', libelle: 'Carte grise', obligatoire: true },
  { cle: 'permis', libelle: 'Permis de conduire', obligatoire: true },
  { cle: 'assurance', libelle: "Attestation d'assurance", obligatoire: true },
  { cle: 'agrement', libelle: 'Agrément du ministère de la Santé', aide: 'Accélère la validation de votre compte.', obligatoire: false },
]
const TAILLE_MAX = 5 * 1024 * 1024
const TYPES_AMBULANCE = { ASSIS: 'Assis', ALLONGE: 'Allongé', MEDICALISE: 'Médicalisé' }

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
  const [ambulance, setAmbulance] = useState(AMBULANCE_VIDE)
  const [pieces, setPieces] = useState({}) // cle -> File
  const [erreur, setErreur] = useState('')
  const [chargement, setChargement] = useState(false)
  const [cree, setCree] = useState(null)

  const changer = (champ) => (e) => setForm({ ...form, [champ]: e.target.value })
  const changerAmbulance = (champ) => (e) => setAmbulance({ ...ambulance, [champ]: e.target.value })

  function choisirPiece(cle, fichier) {
    setErreur('')
    if (fichier && fichier.size > TAILLE_MAX) {
      setErreur(`${PIECES.find((p) => p.cle === cle).libelle} : 5 Mo au plus.`)
      return
    }
    setPieces({ ...pieces, [cle]: fichier })
  }

  /** Ambulancier : formulaire en plusieurs parties (données, ambulance, pièces). Les autres : JSON. */
  function corpsInscription() {
    if (role !== 'AMBULANCIER') return { ...form, role }
    const donnees = new FormData()
    donnees.append('donnees', new Blob([JSON.stringify({ ...form, role })], { type: 'application/json' }))
    donnees.append('ambulance', new Blob([JSON.stringify(ambulance)], { type: 'application/json' }))
    Object.entries(pieces).forEach(([cle, fichier]) => { if (fichier) donnees.append(cle, fichier) })
    return donnees
  }

  async function envoyer(e) {
    e.preventDefault()
    setErreur('')
    setChargement(true)
    try {
      const { data } = await api.post('/users/inscription', corpsInscription())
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
                <label htmlFor="matricule">Numéro d'agrément</label>
                <input id="matricule" value={form.matricule} onChange={changer('matricule')} required />

                <h3 className="titre-partie">Votre ambulance</h3>
                <div className="ligne">
                  <div>
                    <label htmlFor="immatriculation">Immatriculation</label>
                    <input id="immatriculation" value={ambulance.immatriculation} placeholder="12345-A-6" required
                           onChange={changerAmbulance('immatriculation')} />
                    <span className="note">Numéro, lettre, région (ex. 12345-A-6)</span>
                  </div>
                  <div>
                    <label htmlFor="typeAmbulance">Type d'ambulance</label>
                    <select id="typeAmbulance" value={ambulance.typeAmbulance} onChange={changerAmbulance('typeAmbulance')}>
                      {Object.entries(TYPES_AMBULANCE).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
                    </select>
                  </div>
                </div>

                <h3 className="titre-partie">Vos documents</h3>
                <p className="note" style={{ marginTop: 0 }}>
                  Photo ou PDF, 5 Mo au plus par document. Seul l'administrateur d'AmbuGo les consulte, pour vérifier
                  votre compte (loi 09-08 sur la protection des données personnelles).
                </p>
                {PIECES.map((p) => (
                  <div key={p.cle} className="piece">
                    <label htmlFor={p.cle}>{p.libelle}{p.obligatoire ? '' : ' (facultatif)'}</label>
                    {p.aide && <span className="note">{p.aide}</span>}
                    <input id={p.cle} type="file" accept="image/jpeg,image/png,image/webp,application/pdf"
                           capture={p.photo ? 'environment' : undefined} required={p.obligatoire}
                           onChange={(e) => choisirPiece(p.cle, e.target.files[0])} />
                    {p.cle === 'assurance' && (
                      <>
                        <label htmlFor="dateExpirationAssurance">Fin de validité de l'assurance</label>
                        <input id="dateExpirationAssurance" type="date" required value={ambulance.dateExpirationAssurance}
                               min={new Date().toISOString().slice(0, 10)}
                               onChange={changerAmbulance('dateExpirationAssurance')} />
                      </>
                    )}
                  </div>
                ))}
              </>
            )}

            <label htmlFor="motDePasse">Mot de passe</label>
            <input id="motDePasse" type="password" value={form.motDePasse} onChange={changer('motDePasse')} minLength={8} required />

            {role !== 'CLIENT' && (
              <p className="note">
                {role === 'AMBULANCIER'
                  ? "Un administrateur vérifie vos documents avant d'activer votre compte."
                  : 'Votre compte sera vérifié par un administrateur avant activation.'}
              </p>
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
