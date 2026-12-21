/** A room's key tag. The colour says how many guests the room takes. */
export function KeyTag({ room, capacity }: { room: string; capacity: number }) {
  return (
    <svg className={`tag tag-${capacity}`} viewBox="0 0 64 80" role="img" aria-label={`Room ${room}`}>
      <path
        fillRule="evenodd"
        d="M23 1h18l17 18v50a10 10 0 0 1-10 10H16A10 10 0 0 1 6 69V19zM32 9a6 6 0 1 0 0 12 6 6 0 0 0 0-12z"
      />
      <text x="32" y="57" textAnchor="middle">
        {room}
      </text>
    </svg>
  )
}
