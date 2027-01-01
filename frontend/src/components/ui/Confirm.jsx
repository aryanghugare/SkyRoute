import { AlertDialog } from 'radix-ui'

import { errorMessage } from '@/lib/errors'

import { Button } from './Button'
import { Notice } from './Notice'

/** Asks before something that cannot be undone. children is the button that opens the question. */
export function Confirm({ title, text, confirmLabel, cancelLabel = 'Cancel', busy, error, onConfirm, children }) {
  return (
    <AlertDialog.Root>
      <AlertDialog.Trigger asChild>{children}</AlertDialog.Trigger>
      <AlertDialog.Portal>
        <AlertDialog.Overlay className="bg-black/60 fixed inset-0 z-50" />
        <AlertDialog.Content className="bg-page fixed top-1/2 left-1/2 z-50 w-[calc(100%-2rem)] max-w-md -translate-1/2 rounded-lg p-6 shadow-xl">
          <AlertDialog.Title className="text-2xl">{title}</AlertDialog.Title>
          <AlertDialog.Description className="text-muted mt-3">{text}</AlertDialog.Description>
          {error && (
            <Notice tone="error" className="mt-4">
              {errorMessage(error)}
            </Notice>
          )}
          <div className="mt-6 flex flex-wrap justify-end gap-3">
            <AlertDialog.Cancel asChild>
              <Button variant="secondary">{cancelLabel}</Button>
            </AlertDialog.Cancel>
            <Button busy={busy} onClick={onConfirm}>
              {confirmLabel}
            </Button>
          </div>
        </AlertDialog.Content>
      </AlertDialog.Portal>
    </AlertDialog.Root>
  )
}
