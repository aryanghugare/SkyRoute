import { Link } from 'react-router'

import { Button } from '@/components/ui/Button'
import { PageMessage } from '@/components/ui/PageMessage'
import { useTitle } from '@/lib/useTitle'

export function NotFoundPage() {
  useTitle('Page not found')
  return (
    <div className="wrap">
      <PageMessage
        title="This page does not exist"
        action={
          <Button asChild>
            <Link to="/">Go to the start page</Link>
          </Button>
        }
      >
        The address may be mistyped, or the page has moved.
      </PageMessage>
    </div>
  )
}
