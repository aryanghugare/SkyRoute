import { Form, Formik } from 'formik'
import { number, object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { errorMessage, fieldErrors } from '@/lib/errors'

import { useDeleteSeatMapMutation, useSaveSeatMapMutation } from './cabinsApi'
import { CABIN_TYPE } from './labels'

const whole = () =>
  number()
    .transform((value, typed) => (String(typed).trim() === '' ? undefined : value))
    .typeError('Enter a whole number')
    .integer('Enter a whole number')
const rows = (what) => whole().required(`Enter the ${what}`).min(1, 'From 1').max(99, 'At most 99')
const amount = () =>
  number()
    .transform((value, typed) => (String(typed).trim() === '' ? undefined : value))
    .typeError('Enter an amount')
    .min(0, 'Not below 0')

/** 3-3 has six seats in a row. */
const perRow = (layout) => (/^[1-5](-[1-5]){1,2}$/.test(layout) ? layout.split('-').reduce((sum, n) => sum + Number(n), 0) : 0)

/** "4, 16" becomes [4, 16]; anything that is no row number makes it undefined. */
function rowList(text) {
  const parts = text.split(/[\s,]+/).filter(Boolean)
  return parts.every((part) => /^\d{1,2}$/.test(part)) ? [...new Set(parts.map(Number))] : undefined
}

const schemaFor = (capacity) =>
  object({
    name: string().trim().required('Enter a name').max(100, 'At most 100 characters'),
    layout: string()
      .trim()
      .required('Enter the layout')
      .matches(/^[1-5](-[1-5]){1,2}$/, 'The seats between the aisles, e.g. 3-3 or 3-4-3')
      .test('width', 'At most 10 seats in a row', (value) => perRow(value ?? '') <= 10),
    firstRow: rows('first row'),
    totalRows: rows('number of rows').test(
      'fits',
      `The aircraft has only ${capacity} seats in this cabin`,
      (value, { parent }) => !value || perRow(parent.layout ?? '') * value <= capacity,
    ),
    extraLegroomRows: string().test('rows', 'Row numbers with commas between them, e.g. 4, 16', (value) =>
      Boolean(rowList(value ?? '')),
    ),
    windowSurcharge: amount(),
    aisleSurcharge: amount(),
    extraLegroomSurcharge: amount(),
  })

/** The layout of a cabin. The server makes one seat for every place in it. */
export function SeatMapForm({ cabin, seatMap, capacity }) {
  const [save, { error }] = useSaveSeatMapMutation()
  const [remove, removal] = useDeleteSeatMapMutation()
  const seats = seatMap?.seats ?? []
  // The map does not keep its surcharges, the seats do: read them back from a seat of each kind.
  const priceOf = (type) => Number(seats.find((seat) => seat.type === type && !seat.extraLegroom)?.surcharge ?? 0)
  const roomy = seats.find((seat) => seat.extraLegroom)
  const legroom = roomy ? Math.max(0, Number(roomy.surcharge) - (roomy.type === 'MIDDLE' ? 0 : priceOf(roomy.type))) : 0
  const initial = {
    name: seatMap?.name ?? CABIN_TYPE[cabin.type].label,
    layout: seatMap?.layout ?? '',
    firstRow: seatMap?.firstRow ?? '',
    totalRows: seatMap?.totalRows ?? '',
    extraLegroomRows: [...new Set(seats.filter((seat) => seat.extraLegroom).map((seat) => seat.rowNumber))].join(', '),
    windowSurcharge: priceOf('WINDOW') || '',
    aisleSurcharge: priceOf('AISLE') || '',
    extraLegroomSurcharge: legroom || '',
  }
  const schema = schemaFor(capacity)

  async function submit(values, { setErrors }) {
    const cast = schema.cast(values)
    const result = await save({
      id: seatMap?.id,
      cabinClassId: cabin.id,
      name: cast.name,
      layout: cast.layout,
      firstRow: cast.firstRow,
      totalRows: cast.totalRows,
      extraLegroomRows: rowList(values.extraLegroomRows),
      windowSurcharge: cast.windowSurcharge ?? 0,
      aisleSurcharge: cast.aisleSurcharge ?? 0,
      extraLegroomSurcharge: cast.extraLegroomSurcharge ?? 0,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    }
  }

  return (
    <Formik initialValues={initial} validationSchema={schema} onSubmit={submit}>
      {({ values, isSubmitting }) => {
        const planned = perRow(values.layout.trim()) * (Number(values.totalRows) || 0)
        return (
          <Form noValidate>
            <fieldset className="grid gap-5 sm:grid-cols-2">
              <legend className="mb-4 text-xl font-extrabold">Seat map</legend>
              <FormField name="name" label="Name" className="sm:col-span-2" />
              <FormField name="layout" label="Layout" hint="Seats between the aisles, e.g. 3-3" inputClassName="font-data" />
              <FormField name="firstRow" label="First row" inputMode="numeric" maxLength={2} />
              <FormField
                name="totalRows"
                label="Number of rows"
                inputMode="numeric"
                maxLength={2}
                hint={planned > 0 ? `${planned} of ${capacity} seats` : `Up to ${capacity} seats`}
              />
              <FormField name="extraLegroomRows" label="Extra legroom rows" optional hint="E.g. 4, 16" />
              <FormField name="windowSurcharge" label="Window surcharge ₹" optional inputMode="decimal" />
              <FormField name="aisleSurcharge" label="Aisle surcharge ₹" optional inputMode="decimal" />
              <FormField name="extraLegroomSurcharge" label="Legroom surcharge ₹" optional inputMode="decimal" />
            </fieldset>
            {error && (
              <Notice tone="error" className="mt-5">
                {errorMessage(error)}
              </Notice>
            )}
            {seatMap && (
              <p className="text-muted mt-5 text-[0.9375rem]">
                Saving makes all seats again: what you changed on single seats is lost. Departures that are already
                scheduled keep their seats.
              </p>
            )}
            <div className="mt-5 flex flex-wrap gap-3">
              <Button type="submit" busy={isSubmitting}>
                {seatMap ? 'Replace seats' : 'Create seats'}
              </Button>
              {seatMap && (
                <Confirm
                  title="Delete this seat map?"
                  text="Travelers can no longer choose seats in this cabin on new departures."
                  confirmLabel="Delete seat map"
                  cancelLabel="Keep it"
                  busy={removal.isLoading}
                  error={removal.error}
                  onConfirm={() => remove(seatMap.id)}
                >
                  <Button variant="quiet">Delete seat map</Button>
                </Confirm>
              )}
            </div>
          </Form>
        )
      }}
    </Formik>
  )
}
