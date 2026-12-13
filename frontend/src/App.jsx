import { Navigate, Route, Routes } from 'react-router-dom'
import Accueil from './pages/Accueil.jsx'
import Inscription from './pages/Inscription.jsx'
import Espace from './pages/Espace.jsx'
import DemanderAmbulancier from './pages/DemanderAmbulancier.jsx'
import AccueilAmbulancier from './pages/ambulancier/AccueilAmbulancier.jsx'
import EspaceClinique from './pages/clinique/EspaceClinique.jsx'
import RouteProtegee from './auth/RouteProtegee.jsx'

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Accueil />} />
      <Route path="/inscription" element={<Inscription />} />
      <Route path="/espace" element={<RouteProtegee><Espace /></RouteProtegee>} />
      <Route path="/demander" element={<RouteProtegee><DemanderAmbulancier /></RouteProtegee>} />
      <Route path="/ambulancier" element={<RouteProtegee><AccueilAmbulancier /></RouteProtegee>} />
      <Route path="/clinique" element={<RouteProtegee><EspaceClinique /></RouteProtegee>} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
