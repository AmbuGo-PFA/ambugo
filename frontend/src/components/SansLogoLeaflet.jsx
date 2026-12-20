import { useEffect } from 'react'
import { useMap } from 'react-leaflet'

/**
 * Retire « Leaflet » et son drapeau en bas de la carte.
 * La mention « © OpenStreetMap » reste : la licence des fonds de carte l'exige.
 */
export default function SansLogoLeaflet() {
  const map = useMap()
  useEffect(() => { map.attributionControl.setPrefix(false) }, [map])
  return null
}
