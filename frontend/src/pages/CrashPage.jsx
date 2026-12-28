import { Button } from '@/components/ui/Button'
import { PageMessage } from '@/components/ui/PageMessage'

/** Shown when a page fails to render, so nobody is left with a white screen. */
export function CrashPage() {
  return (
    <main className="wrap">
      <PageMessage
        title="Something went wrong on this page"
        action={<Button onClick={() => window.location.assign('/')}>Go to the start page</Button>}
      >
        Load the page again. If it keeps happening, start again from the start page.
      </PageMessage>
    </main>
  )
}
