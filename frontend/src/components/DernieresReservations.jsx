import { STATUTS_MISSION } from './SuiviMission.jsx'
import { mad, quand, useChargement } from './ux.jsx'

const COULEURS = { TERMINEE: 'vert', ANNULEE: 'gris' }

/** Supervision : les 20 dernières réservations (GET /reservations/recentes), la plus récente d'abord. */
export default function DernieresReservations() {
  const [reservations, erreur] = useChargement('/reservations/recentes', 30000)

  return (
    <section className="ux-carte" style={{ marginTop: 24 }}>
      <div className="ux-entete">
        <h2>Dernières réservations</h2>
        <span className="ux-droite">La plus récente en premier · mise à jour toutes les 30 s</span>
      </div>
      {erreur && <div className="erreur" style={{ marginTop: 10 }}>{erreur}</div>}
      {reservations?.length === 0 && <div className="ux-discret" style={{ marginTop: 8 }}>Aucune réservation pour l'instant.</div>}
      {reservations?.length > 0 && (
        <div className="ux-tableau">
          <table>
            <thead>
              <tr>
                <th scope="col">Heure</th>
                <th scope="col">Client</th>
                <th scope="col">Ambulancier</th>
                <th scope="col">Trajet</th>
                <th scope="col" className="droite">Prix</th>
                <th scope="col">Étape</th>
              </tr>
            </thead>
            <tbody>
              {reservations.map((r) => (
                <tr key={r.id}>
                  <td>{quand(r.dateCreation)}</td>
                  <td><b>{r.nomClient ?? '—'}</b></td>
                  <td>{r.nomAmbulancier ?? '—'}</td>
                  <td>{r.adresseDepart ? `${r.adresseDepart} → ${r.adresseDestination}` : `Demande n° ${r.demandeId}`}</td>
                  <td className="droite">{mad(r.prix)}</td>
                  <td>
                    <span className={`ux-badge ${COULEURS[r.statut] ?? 'bleu'}`}>
                      {STATUTS_MISSION[r.statut]}{r.noteDonnee != null ? ` ★ ${r.noteDonnee}` : ''}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
