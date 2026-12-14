/** Logo AmbuGo : croix blanche sur carré rouge, « Go » en bleu (AMB-50). */
export default function Logo({ taille = 36, clair = false }) {
  return (
    <span className={`marque${clair ? ' marque-claire' : ''}`}>
      <svg width={taille} height={taille} viewBox="0 0 36 36" aria-hidden="true">
        <rect width="36" height="36" rx="9" fill="#D92D20" />
        <path d="M15 8h6v7h7v6h-7v7h-6v-7H8v-6h7z" fill="#FFFFFF" />
      </svg>
      <span>Ambu<span className="marque-go">Go</span></span>
    </span>
  )
}
