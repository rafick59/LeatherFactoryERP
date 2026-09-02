/**
 * Symbole Mégisserie North Africa.
 *
 * Le tracé est inclus dans le bundle plutôt que chargé depuis /logo-mna-mark.svg :
 * la marque apparaît sur l'écran de connexion, avant toute requête réseau réussie,
 * et ne doit pas dépendre d'un aller-retour. La source de vérité reste
 * `frontend/public/logo-mna-mark.svg`, dont ce composant est la transcription.
 */
export function BrandMark({ size = 38 }: { size?: number }) {
  return (
    <svg
      className="brand-mark" width={size} height={size} viewBox="0 0 64 64"
      role="img" aria-label="Mégisserie North Africa"
    >
      <defs>
        <linearGradient id="brandMarkFond" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#237f65" />
          <stop offset="1" stopColor="#124838" />
        </linearGradient>
      </defs>
      <rect width="64" height="64" rx="15" fill="url(#brandMarkFond)" />
      {/* Monogramme M : lisible jusqu'en favicon 16 px. */}
      <path
        fill="none" stroke="#f4efe3" strokeWidth="6.2" strokeLinecap="round" strokeLinejoin="round"
        d="M17 43.5V22l15 14.5L47 22v21.5"
      />
      {/* Bande de cuir sur laquelle repose le monogramme. */}
      <path stroke="#c9922f" strokeWidth="4" strokeLinecap="round" d="M17 51h30" />
    </svg>
  )
}
