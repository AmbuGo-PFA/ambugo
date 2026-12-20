import { useEffect, useState } from 'react'
import { useAuth } from 'react-oidc-context'
import api, { messageErreur } from '../api.js'
import { rolesDuToken } from '../auth/oidcConfig.js'
import AppLayout, { TitrePage } from '../components/AppLayout.jsx'
import CarteTrajet from '../components/CarteTrajet.jsx'
import MesDemandes, { TYPES } from '../components/MesDemandes.jsx'
import { useChargement } from '../components/ux.jsx'

const ONGLETS_CLIENT = [
  { cle: 'demander', libelle: 'Demander un transport' },
  { cle: 'demandes', libelle: 'Mes demandes' },
]

const VIDE = { adresseDepart: '', adresseDestination: '', dateSouhaitee: '', typeTransport: 'ASSIS' }

/** Adresse lisible d'un point (OpenStreetMap / Nominatim). Chaîne vide si le service ne répond pas. */
async function adresseDe({ lat, lng }) {
  try {
    const rep = await fetch(
      `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${lat}&lon=${lng}&accept-language=fr`)
    if (!rep.ok) return ''
    const data = await rep.json()
    // on garde les 3 premières parties : "12, Boulevard Zerktouni, Maârif"
    return (data.display_name || '').split(',').slice(0, 3).map((p) => p.trim()).join(', ')
  } catch {
    return ''
  }
}

/** Date et heure actuelles au format attendu par <input type="datetime-local">. */
function maintenant() {
  const d = new Date()
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset())
  return d.toISOString().slice(0, 16)
}

export default function DemanderAmbulancier() {
  const auth = useAuth()
  const [form, setForm] = useState(VIDE)
  const [depart, setDepart] = useState(null)
  const [destination, setDestination] = useState(null)
  const [pointActif, setPointActif] = useState('depart') // le prochain clic place ce point
  const [erreur, setErreur] = useState('')
  const [info, setInfo] = useState('')
  const [envoi, setEnvoi] = useState(false)
  const [rafraichir, setRafraichir] = useState(0)
  const [cliniques, setCliniques] = useState([])
  const [cliniqueId, setCliniqueId] = useState(null) // destination = une clinique AmbuGo (facultatif)
  const [onglet, setOnglet] = useState('demander')
  // une seule demande à la fois : tant qu'un transport est en cours, on ne peut pas en refaire une
  const [mesDemandes] = useChargement(`/demandes/mes-demandes?r=${rafraichir}`, 30000)
  const transportEnCours = (mesDemandes ?? []).some((d) => ['EN_ATTENTE_OFFRES', 'CONFIRMEE', 'EN_COURS'].includes(d.statut))

  useEffect(() => {
    api.get('/cliniques').then(({ data }) => setCliniques(data)).catch(() => setCliniques([]))
  }, [])

  const cliniqueChoisie = cliniques.find((c) => c.id === cliniqueId)

  function choisirClinique(e) {
    const id = e.target.value ? Number(e.target.value) : null
    setCliniqueId(id)
    const c = cliniques.find((x) => x.id === id)
    if (c) {
      setDestination({ lat: c.lat, lng: c.lng })
      setForm((f) => ({ ...f, adresseDestination: `${c.nom}, ${c.adresse}` }))
      setPointActif('depart')
    }
  }

  const changer = (champ) => (e) => setForm((f) => ({ ...f, [champ]: e.target.value }))

  async function clicCarte(point) {
    if (pointActif === 'depart') {
      setDepart(point)
      setPointActif('destination')
      const adresse = await adresseDe(point)
      if (adresse) setForm((f) => ({ ...f, adresseDepart: adresse }))
    } else {
      setDestination(point)
      setCliniqueId(null) // destination placée à la main : ce n'est plus une clinique AmbuGo
      const adresse = await adresseDe(point)
      if (adresse) setForm((f) => ({ ...f, adresseDestination: adresse }))
    }
  }

  async function envoyer(e) {
    e.preventDefault()
    setErreur('')
    setInfo('')
    if (!depart || !destination) {
      setErreur('Placez le départ et la destination sur la carte')
      return
    }
    setEnvoi(true)
    try {
      await api.post('/demandes', {
        adresseDepart: form.adresseDepart,
        latDepart: depart.lat,
        lngDepart: depart.lng,
        adresseDestination: form.adresseDestination,
        latDestination: destination.lat,
        lngDestination: destination.lng,
        cliniqueId, // null si la destination n'est pas une clinique AmbuGo
        dateSouhaitee: form.dateSouhaitee,
        typeTransport: form.typeTransport,
      })
      setInfo('Demande envoyée ! Les ambulanciers proches vont vous proposer leur prix.')
      setForm(VIDE)
      setDepart(null)
      setDestination(null)
      setPointActif('depart')
      setCliniqueId(null)
      setRafraichir((n) => n + 1)
      setOnglet('demandes') // les offres arrivent dans « Mes demandes »
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(false)
    }
  }

  const estClient = rolesDuToken(auth.user).includes('CLIENT')

  return (
    <AppLayout espace="Client" onglets={ONGLETS_CLIENT} actif={onglet} onOnglet={setOnglet}>
      {!estClient ? (
        <div className="erreur">Cette page est réservée aux clients.</div>
      ) : onglet === 'demandes' ? (
        <>
          <TitrePage titre="Mes demandes">Votre transport en cours en haut, les anciens dans l'historique.</TitrePage>
          {info && <div className="info">{info}</div>}
          <MesDemandes rafraichir={rafraichir} />
        </>
      ) : (
        <>
          <TitrePage titre="Demander un ambulancier">
            Indiquez le trajet : les ambulanciers proches vous envoient leur prix.
          </TitrePage>

          <div className="app-grille">
            <form onSubmit={envoyer} className="formulaire app-carte">
              <label>Point à placer sur la carte</label>
              <div className="choix-role">
                <button type="button" className={pointActif === 'depart' ? 'actif' : ''}
                        onClick={() => setPointActif('depart')}>
                  Départ {depart ? '✓' : ''}
                </button>
                <button type="button" className={pointActif === 'destination' ? 'actif' : ''}
                        onClick={() => setPointActif('destination')}>
                  Destination {destination ? '✓' : ''}
                </button>
              </div>

              <label htmlFor="adresseDepart">Adresse de départ</label>
              <input id="adresseDepart" value={form.adresseDepart} onChange={changer('adresseDepart')}
                     placeholder="Cliquez sur la carte ou saisissez l'adresse" required />

              <label htmlFor="clinique">Clinique AmbuGo</label>
              <select id="clinique" value={cliniqueId ?? ''} onChange={choisirClinique}>
                <option value="">Autre destination</option>
                {cliniques.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nom} · {c.litsLibres} lit{c.litsLibres > 1 ? 's' : ''} libre{c.litsLibres > 1 ? 's' : ''}
                  </option>
                ))}
              </select>
              {cliniqueChoisie && (
                <p className="note">
                  {cliniqueChoisie.specialites.length > 0
                    ? cliniqueChoisie.specialites.map((s) => `${s.nom} (${s.litsLibres} libre${s.litsLibres > 1 ? 's' : ''})`).join(' · ')
                    : 'Aucune spécialité renseignée.'}
                </p>
              )}

              <label htmlFor="adresseDestination">Adresse de destination</label>
              <input id="adresseDestination" value={form.adresseDestination} onChange={changer('adresseDestination')}
                     placeholder="Hôpital, clinique, domicile…" required />

              <label htmlFor="dateSouhaitee">Date et heure souhaitées</label>
              <input id="dateSouhaitee" type="datetime-local" min={maintenant()}
                     value={form.dateSouhaitee} onChange={changer('dateSouhaitee')} required />

              <label>Type de transport</label>
              <div className="choix-role">
                {Object.entries(TYPES).map(([valeur, libelle]) => (
                  <button key={valeur} type="button"
                          className={form.typeTransport === valeur ? 'actif' : ''}
                          onClick={() => setForm((f) => ({ ...f, typeTransport: valeur }))}>
                    {libelle}
                  </button>
                ))}
              </div>

              {erreur && <div className="erreur">{erreur}</div>}

              {transportEnCours && (
                <div className="info">
                  Vous avez déjà un transport en cours.{' '}
                  <button type="button" className="ux-lien" style={{ margin: 0 }} onClick={() => setOnglet('demandes')}>
                    Voir Mes demandes
                  </button>
                </div>
              )}

              <button type="submit" disabled={envoi || transportEnCours}>
                {envoi ? 'Envoi…' : 'Envoyer la demande'}
              </button>
            </form>

            <div className="app-carte app-carte-carte">
              <p className="note">
                Cliquez sur la carte pour placer le <b>départ</b> (bleu), puis la <b>destination</b> (rouge).
              </p>
              <CarteTrajet depart={depart} destination={destination} onClic={clicCarte} />
            </div>
          </div>
        </>
      )}
    </AppLayout>
  )
}
