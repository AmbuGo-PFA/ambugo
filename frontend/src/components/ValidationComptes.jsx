import { useEffect, useState } from 'react'
import api, { messageErreur } from '../api.js'
import { quand } from './ux.jsx'
import '../documents.css'

const LIBELLES = { AMBULANCIER: 'Ambulancier', GESTIONNAIRE_CLINIQUE: 'Clinique' }
const TYPES_AMBULANCE = { ASSIS: 'Assis', ALLONGE: 'Allongé', MEDICALISE: 'Médicalisé' }
const PIECES_OBLIGATOIRES = [
  ['PHOTO_AMBULANCE', "Photo de l'ambulance"],
  ['CARTE_GRISE', 'Carte grise'],
  ['PERMIS', 'Permis de conduire'],
  ['ASSURANCE', "Attestation d'assurance"],
]

/** Télécharge une pièce avec le token (une balise <img src> ne l'enverrait pas) et renvoie une adresse locale. */
async function adresseFichier(doc) {
  const { data } = await api.get(`/users/admin/documents/${doc.id}/fichier`, { responseType: 'blob' })
  return URL.createObjectURL(data)
}

/** Une pièce : miniature (photo) ou icône (PDF), clic = grande visionneuse. */
function Piece({ doc, onOuvrir }) {
  const [miniature, setMiniature] = useState(null)
  const estImage = doc.typeContenu.startsWith('image/')

  useEffect(() => {
    if (!estImage) return undefined
    let adresse
    adresseFichier(doc).then((a) => { adresse = a; setMiniature(a) }).catch(() => {})
    return () => { if (adresse) URL.revokeObjectURL(adresse) }
  }, [doc.id, estImage])

  return (
    <div className="piece-carte">
      <button type="button" className="apercu" onClick={() => onOuvrir(doc)} aria-label={`Ouvrir : ${doc.libelle}`}>
        {miniature ? <img src={miniature} alt="" /> : <span>{estImage ? 'Chargement…' : 'Document PDF'}</span>}
      </button>
      <div className="legende">
        <b>{doc.libelle}</b>
        {doc.dateExpiration && (
          <span className={`ux-badge ${doc.expire ? 'rouge' : 'vert'}`}>
            {doc.expire ? 'Expirée le ' : "Valable jusqu'au "}{new Date(doc.dateExpiration).toLocaleDateString('fr-FR')}
          </span>
        )}
      </div>
    </div>
  )
}

/** Grande visionneuse : photo ou PDF, fermée par Échap ou le bouton. */
function Visionneuse({ doc, onFermer }) {
  const [adresse, setAdresse] = useState(null)
  const [erreur, setErreur] = useState('')

  useEffect(() => {
    let a
    adresseFichier(doc).then((x) => { a = x; setAdresse(x) }).catch((err) => setErreur(messageErreur(err)))
    return () => { if (a) URL.revokeObjectURL(a) }
  }, [doc.id])

  useEffect(() => {
    const echap = (e) => { if (e.key === 'Escape') onFermer() }
    window.addEventListener('keydown', echap)
    return () => window.removeEventListener('keydown', echap)
  }, [onFermer])

  return (
    <div className="visionneuse" role="dialog" aria-modal="true" aria-label={doc.libelle}>
      <div className="barre">
        <b>{doc.libelle}</b><span className="note" style={{ color: '#C9D6EE' }}>{doc.nomFichier}</span>
        <button type="button" className="petit secondaire" onClick={onFermer} autoFocus>Fermer</button>
      </div>
      <div className="contenu">
        {erreur && <div className="erreur">{erreur}</div>}
        {adresse && (doc.typeContenu.startsWith('image/')
          ? <img src={adresse} alt={doc.libelle} />
          : <iframe src={adresse} title={doc.libelle} />)}
      </div>
    </div>
  )
}

/** Un compte en attente : identité, ambulance, pièces, et la décision (refus avec motif). */
function Dossier({ compte, onDecide }) {
  const [docs, setDocs] = useState(null)
  const [ouvert, setOuvert] = useState(null)
  const [refus, setRefus] = useState(false)
  const [motif, setMotif] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const [erreur, setErreur] = useState('')
  const ambulancier = compte.role === 'AMBULANCIER'

  useEffect(() => {
    if (!ambulancier) return
    api.get(`/users/admin/${compte.id}/documents`)
      .then(({ data }) => setDocs(data))
      .catch((err) => setErreur(messageErreur(err)))
  }, [compte.id, ambulancier])

  const presents = new Set((docs ?? []).map((d) => d.type))
  const manquantes = ambulancier && docs ? PIECES_OBLIGATOIRES.filter(([t]) => !presents.has(t)) : []
  const assuranceExpiree = (docs ?? []).some((d) => d.type === 'ASSURANCE' && d.expire)
  const dossierComplet = !ambulancier || (docs && manquantes.length === 0 && !assuranceExpiree)

  async function decider(action) {
    setErreur('')
    setEnvoi(true)
    try {
      await api.put(`/users/admin/${compte.id}/${action}`, action === 'refuser' ? { motif } : undefined)
      onDecide(compte.id)
    } catch (err) {
      setErreur(messageErreur(err))
      setEnvoi(false)
    }
  }

  return (
    <article className="dossier">
      <div className="dossier-entete">
        <div>
          <b>{compte.prenom} {compte.nom}</b> <span className="badge">{LIBELLES[compte.role]}</span>
          <div className="note">
            {compte.email}{compte.telephone ? ` · ${compte.telephone}` : ''}
            {compte.matricule ? ` · agrément ${compte.matricule}` : ''}
            {compte.dateCreation ? ` · inscrit ${quand(compte.dateCreation)}` : ''}
          </div>
          {ambulancier && compte.immatriculation && (
            <div style={{ marginTop: 4, fontSize: 14 }}>
              Ambulance <b>{compte.immatriculation}</b> · {TYPES_AMBULANCE[compte.typeAmbulance] ?? compte.typeAmbulance}
            </div>
          )}
        </div>
        {!refus && (
          <div className="actions">
            <button type="button" className="petit" disabled={envoi || !dossierComplet} onClick={() => decider('valider')}
                    title={dossierComplet ? '' : 'Dossier incomplet ou assurance expirée'}>
              Valider
            </button>
            <button type="button" className="petit refuser" disabled={envoi} onClick={() => setRefus(true)}>Refuser…</button>
          </div>
        )}
      </div>

      {erreur && <div className="erreur" style={{ marginTop: 10 }}>{erreur}</div>}

      {ambulancier && (
        <>
          {docs === null && !erreur && <p className="note">Chargement des documents…</p>}
          {docs && (
            <div className="pieces-grille">
              {docs.map((d) => <Piece key={d.id} doc={d} onOuvrir={setOuvert} />)}
              {manquantes.map(([t, libelle]) => (
                <div key={t} className="piece-manquante">{libelle} : manquante</div>
              ))}
            </div>
          )}
          {docs && !dossierComplet && (
            <p className="note" style={{ color: 'var(--urgence-texte)' }}>
              {assuranceExpiree ? "L'assurance est expirée : " : 'Dossier incomplet : '}
              refusez avec un motif pour que l'ambulancier se réinscrive avec les bons documents.
            </p>
          )}
        </>
      )}

      {refus && (
        <div className="ux-actions">
          <label htmlFor={`motif-${compte.id}`} className="ux-discret">Motif du refus</label>
          <input id={`motif-${compte.id}`} value={motif} maxLength={255} autoFocus
                 placeholder="Ex. Permis illisible, renvoyez une photo nette"
                 onChange={(e) => setMotif(e.target.value)} />
          <button type="button" className="petit secondaire" onClick={() => { setRefus(false); setMotif('') }}>Annuler</button>
          <button type="button" className="petit refuser" disabled={envoi} onClick={() => decider('refuser')}>
            Confirmer le refus
          </button>
        </div>
      )}

      {ouvert && <Visionneuse doc={ouvert} onFermer={() => setOuvert(null)} />}
    </article>
  )
}

/** Comptes ambulanciers et cliniques en attente, pour l'administrateur. */
export default function ValidationComptes({ onChange }) {
  const [comptes, setComptes] = useState(null)
  const [erreur, setErreur] = useState('')

  useEffect(() => {
    api.get('/users/admin/en-attente')
      .then(({ data }) => setComptes(data))
      .catch((err) => setErreur(messageErreur(err)))
  }, [])

  function decide(id) {
    setComptes((liste) => liste.filter((c) => c.id !== id))
    onChange?.() // le compteur de l'onglet se met à jour
  }

  return (
    <section className="validation">
      <h2>Comptes à valider</h2>
      <p className="note">Vérifiez chaque document (cliquez pour l'agrandir) avant de valider un ambulancier.</p>
      {erreur && <div className="erreur">{erreur}</div>}
      {comptes?.length === 0 && <p className="note">Aucun compte en attente.</p>}
      {comptes?.map((c) => <Dossier key={c.id} compte={c} onDecide={decide} />)}
    </section>
  )
}
