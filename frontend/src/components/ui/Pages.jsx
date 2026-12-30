import { Button } from './Button'

/** Previous and next page. page starts at 1. */
export function Pages({ page, last, onChange }) {
  return (
    <nav aria-label="Pages" className="mt-8 flex items-center justify-center gap-4">
      <Button variant="secondary" disabled={page <= 1} onClick={() => onChange(Math.min(page - 1, last))}>
        Previous
      </Button>
      <span>
        Page {page} of {last}
      </span>
      <Button variant="secondary" disabled={page >= last} onClick={() => onChange(page + 1)}>
        Next
      </Button>
    </nav>
  )
}
