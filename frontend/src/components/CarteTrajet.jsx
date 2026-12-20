import { CircleMarker, MapContainer, Polyline, TileLayer, Tooltip, useMapEvents } from 'react-leaflet'
import SansLogoLeaflet from './SansLogoLeaflet.jsx'
import 'leaflet/dist/leaflet.css'

const CASABLANCA = [33.5731, -7.5898]

/** Transmet chaque clic sur la carte au composant parent. */
function ClicCarte({ onClic }) {
  useMapEvents({ click: (e) => onClic({ lat: e.latlng.lat, lng: e.latlng.lng }) })
  return null
}

/**
 * Carte OpenStreetMap : le départ (vert) et la destination (rouge) sont placés par clic.
 * On utilise des cercles plutôt que les marqueurs Leaflet par défaut, dont les images
 * ne se chargent pas correctement avec Vite.
 */
export default function CarteTrajet({ depart, destination, onClic }) {
  return (
    <MapContainer center={CASABLANCA} zoom={12} className="carte-trajet">
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
        url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
      />
      <SansLogoLeaflet />
      <ClicCarte onClic={onClic} />

      {depart && (
        <CircleMarker center={[depart.lat, depart.lng]} radius={9}
                      pathOptions={{ color: '#174AA8', fillColor: '#1F5FD6', fillOpacity: 0.9 }}>
          <Tooltip permanent direction="top" offset={[0, -8]}>Départ</Tooltip>
        </CircleMarker>
      )}
      {destination && (
        <CircleMarker center={[destination.lat, destination.lng]} radius={9}
                      pathOptions={{ color: '#991b1b', fillColor: '#dc2626', fillOpacity: 0.9 }}>
          <Tooltip permanent direction="top" offset={[0, -8]}>Destination</Tooltip>
        </CircleMarker>
      )}
      {depart && destination && (
        <Polyline positions={[[depart.lat, depart.lng], [destination.lat, destination.lng]]}
                  pathOptions={{ color: '#6b7280', dashArray: '6 6', weight: 2 }} />
      )}
    </MapContainer>
  )
}
