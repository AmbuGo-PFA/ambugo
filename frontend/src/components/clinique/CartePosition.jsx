import { CircleMarker, MapContainer, TileLayer, Tooltip, useMapEvents } from 'react-leaflet'
import SansLogoLeaflet from '../SansLogoLeaflet.jsx'
import 'leaflet/dist/leaflet.css'

const CASABLANCA = [33.5731, -7.5898]

function ClicCarte({ onClic }) {
  useMapEvents({ click: (e) => onClic({ lat: e.latlng.lat, lng: e.latlng.lng }) })
  return null
}

/** Carte avec un seul point (la clinique), déplacé à chaque clic. Même principe que CarteTrajet. */
export default function CartePosition({ position, libelle, onClic }) {
  const centre = position ? [position.lat, position.lng] : CASABLANCA
  return (
    <MapContainer center={centre} zoom={13} className="carte-trajet">
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
        url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
      />
      <SansLogoLeaflet />
      <ClicCarte onClic={onClic} />
      {position && (
        <CircleMarker center={[position.lat, position.lng]} radius={9}
                      pathOptions={{ color: '#174AA8', fillColor: '#1F5FD6', fillOpacity: 0.9 }}>
          <Tooltip permanent direction="top" offset={[0, -8]}>{libelle || 'Ma clinique'}</Tooltip>
        </CircleMarker>
      )}
    </MapContainer>
  )
}
