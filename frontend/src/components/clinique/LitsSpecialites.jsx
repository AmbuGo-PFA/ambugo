import { useEffect, useState } from 'react'
import api, { messageErreur } from '../../api.js'

const VIDE = { nom: '', litsTotal: '', litsLibres: '' }

/**
 * Les spécialités de la clinique et leurs lits (AMB-34).
 * Les boutons − et + changent seulement les lits libres (PATCH .../lits-libres).
 */
export default function LitsSpecialites() {
  const [specialites, setSpecialites] = useState(null)
  const [form, setForm] = useState(VIDE)
  const [erreur, setErreur] = useState('')
  const [envoi, setEnvoi] = useState(false)

  useEffect(() => {
    api.get('/cliniques/ma-clinique/specialites')
      .then(({ data }) => setSpecialites(data))
      .catch((err) => setErreur(messageErreur(err)))
  }, [])

  const remplacer = (data) =>
    setSpecialites((liste) => liste.map((s) => (s.id === data.id ? data : s)))

  async function changerLibres(s, delta) {
    setErreur('')
    try {
      const { data } = await api.patch(`/cliniques/ma-clinique/specialites/${s.id}/lits-libres`,
        { litsLibres: s.litsLibres + delta })
      remplacer(data)
    } catch (err) {
      setErreur(messageErreur(err))
    }
  }

  async function supprimer(s) {
    if (!window.confirm(`Supprimer la spécialité « ${s.nom} » ?`)) return
    setErreur('')
    try {
      await api.delete(`/cliniques/ma-clinique/specialites/${s.id}`)
      setSpecialites((liste) => liste.filter((x) => x.id !== s.id))
    } catch (err) {
      setErreur(messageErreur(err))
    }
  }

  async function ajouter(e) {
    e.preventDefault()
    setErreur('')
    setEnvoi(true)
    try {
      const { data } = await api.post('/cliniques/ma-clinique/specialites', {
        nom: form.nom,
        litsTotal: Number(form.litsTotal),
        litsLibres: Number(form.litsLibres),
      })
      setSpecialites((liste) => [...liste, data].sort((a, b) => a.nom.localeCompare(b.nom, 'fr')))
      setForm(VIDE)
    } catch (err) {
      setErreur(messageErreur(err))
    } finally {
      setEnvoi(false)
    }
  }

  const totalLibres = specialites?.reduce((n, s) => n + s.litsLibres, 0) ?? 0
  const totalLits = specialites?.reduce((n, s) => n + s.litsTotal, 0) ?? 0
  const changer = (champ) => (e) => setForm((f) => ({ ...f, [champ]: e.target.value }))

  return (
    <section className="validation">
      <div className="entete">
        <h2>Lits et spécialités</h2>
        {specialites?.length > 0 && (
          <span className="badge">{totalLibres} lits libres sur {totalLits}</span>
        )}
      </div>
      <p className="note">Les clients voient vos lits libres quand ils choisissent une clinique.</p>

      {erreur && <div className="erreur" role="alert">{erreur}</div>}
      {specialites === null && !erreur && <p className="note">Chargement…</p>}
      {specialites?.length === 0 && <p className="note">Aucune spécialité pour l'instant. Ajoutez-en une ci-dessous.</p>}

      {specialites?.length > 0 && (
        <div className="tableau-defilant">
          <table className="tableau">
            <thead>
              <tr><th>Spécialité</th><th>Lits au total</th><th>Lits libres</th><th>État</th><th><span className="masque">Actions</span></th></tr>
            </thead>
            <tbody>
              {specialites.map((s) => (
                <tr key={s.id}>
                  <td><b>{s.nom}</b></td>
                  <td>{s.litsTotal}</td>
                  <td>
                    <div className="compteur">
                      <button type="button" aria-label={`Retirer un lit libre en ${s.nom}`}
                              disabled={s.litsLibres <= 0} onClick={() => changerLibres(s, -1)}>−</button>
                      <span>{s.litsLibres}</span>
                      <button type="button" aria-label={`Ajouter un lit libre en ${s.nom}`}
                              disabled={s.litsLibres >= s.litsTotal} onClick={() => changerLibres(s, 1)}>+</button>
                    </div>
                  </td>
                  <td>
                    {s.litsLibres > 0
                      ? <span className="statut statut-TERMINEE">Disponible</span>
                      : <span className="statut statut-ANNULEE">Complet</span>}
                  </td>
                  <td className="droite">
                    <button className="petit refuser" onClick={() => supprimer(s)}>Supprimer</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <h2 className="titre-page">Ajouter une spécialité</h2>
      <form onSubmit={ajouter} className="ajout-specialite">
        <div>
          <label htmlFor="spe-nom">Spécialité</label>
          <input id="spe-nom" value={form.nom} onChange={changer('nom')} placeholder="Ex. Pneumologie"
                 maxLength={100} required />
        </div>
        <div>
          <label htmlFor="spe-total">Lits au total</label>
          <input id="spe-total" type="number" min="0" max="5000" value={form.litsTotal}
                 onChange={changer('litsTotal')} required />
        </div>
        <div>
          <label htmlFor="spe-libres">Lits libres</label>
          <input id="spe-libres" type="number" min="0" value={form.litsLibres}
                 onChange={changer('litsLibres')} required />
        </div>
        <button type="submit" disabled={envoi}>{envoi ? 'Ajout…' : 'Ajouter'}</button>
      </form>
    </section>
  )
}
