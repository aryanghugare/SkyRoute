import { Form, Formik } from 'formik'
import { object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { errorMessage, fieldErrors } from '@/lib/errors'
import { bagsText, changesText, refundText } from '@/lib/fareText'
import { amount, whole } from '@/lib/validation'

import {
  useDeleteBaggageMutation,
  useDeleteFareRulesMutation,
  useSaveBaggageMutation,
  useSaveFareRulesMutation,
} from './faresApi'
import { Check } from './parts'

const text = (value) => (value === null || value === undefined ? '' : String(value))

const rulesSchema = object({
  ruleName: string().trim().required('Enter a name').max(100, 'At most 100 characters'),
  changeFee: amount(),
  cancellationFee: amount(),
  refundDeadlineDays: whole().min(0, 'Not below 0').max(365, 'At most 365'),
  changeDeadlineHours: whole().min(0, 'Not below 0').max(720, 'At most 720'),
})

/** Whether a booking of this fare can be changed or cancelled, and for how much. */
export function RulesForm({ fare }) {
  const { rules } = fare
  const [save, saving] = useSaveFareRulesMutation()
  const [remove, removal] = useDeleteFareRulesMutation()
  const initial = {
    ruleName: rules?.ruleName ?? 'Standard',
    changeable: rules?.changeable ?? true,
    refundable: rules?.refundable ?? false,
    changeFee: rules?.changeFee || '',
    cancellationFee: rules?.cancellationFee || '',
    refundDeadlineDays: text(rules?.refundDeadlineDays),
    changeDeadlineHours: text(rules?.changeDeadlineHours),
  }

  async function submit(values, { setErrors }) {
    const cast = rulesSchema.cast(values)
    const result = await save({
      id: rules?.id,
      fareId: fare.id,
      ruleName: cast.ruleName,
      changeable: values.changeable,
      refundable: values.refundable,
      changeFee: cast.changeFee ?? 0,
      cancellationFee: cast.cancellationFee ?? 0,
      refundDeadlineDays: cast.refundDeadlineDays ?? null,
      changeDeadlineHours: cast.changeDeadlineHours ?? null,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    }
  }

  return (
    <Formik initialValues={initial} validationSchema={rulesSchema} onSubmit={submit}>
      {({ isSubmitting, dirty }) => (
        <Form noValidate>
          <fieldset className="grid gap-x-5 gap-y-4 sm:grid-cols-2">
            <legend className="mb-3 text-xl font-extrabold">Changes and refunds</legend>
            <Told fare={fare} missing={!rules} what="rules">
              {rules && `Travelers read: date change ${changesText(fare).toLowerCase()}, refund ${refundText(fare).toLowerCase()}.`}
            </Told>
            <FormField name="ruleName" label="Name of the rules" className="sm:col-span-2" />
            <Check name="changeable">The date can be changed</Check>
            <Check name="refundable">Cancelling gives money back</Check>
            <FormField name="changeFee" label="Change fee ₹" optional inputMode="decimal" />
            <FormField
              name="changeDeadlineHours"
              label="Change deadline"
              optional
              hint="Hours before departure"
              inputMode="numeric"
              maxLength={3}
            />
            <FormField name="cancellationFee" label="Cancellation fee ₹" optional inputMode="decimal" />
            <FormField
              name="refundDeadlineDays"
              label="Refund deadline"
              optional
              hint="Days before departure"
              inputMode="numeric"
              maxLength={3}
            />
          </fieldset>
          <Outcome saving={saving} dirty={dirty} />
          <Actions
            label={rules ? 'Save rules' : 'Add rules'}
            busy={isSubmitting}
            removal={removal}
            onRemove={rules && (() => remove(rules.id))}
            what="rules"
          />
        </Form>
      )}
    </Formik>
  )
}

const pieces = (what) => whole().required(`Enter the number of ${what}`).min(0, 'Not below 0').max(5, 'At most 5')
const weight = () => amount().moreThan(0, 'Above 0').max(50, 'At most 50')

const baggageSchema = object({
  name: string().trim().required('Enter a name').max(100, 'At most 100 characters'),
  cabinPieces: pieces('cabin bags'),
  cabinWeightPerPiece: weight(),
  checkInPieces: pieces('checked bags'),
  checkInWeightPerPiece: weight(),
})

/** The bags a traveler may bring on this fare. */
export function BaggageForm({ fare }) {
  const policy = fare.baggagePolicy
  const [save, saving] = useSaveBaggageMutation()
  const [remove, removal] = useDeleteBaggageMutation()
  const initial = {
    name: policy?.name ?? 'Standard',
    cabinPieces: text(policy?.cabinPieces ?? 1),
    cabinWeightPerPiece: text(policy?.cabinWeightPerPiece),
    checkInPieces: text(policy?.checkInPieces ?? 1),
    checkInWeightPerPiece: text(policy?.checkInWeightPerPiece),
    priorityBaggage: policy?.priorityBaggage ?? false,
  }

  async function submit(values, { setErrors }) {
    const cast = baggageSchema.cast(values)
    const result = await save({
      id: policy?.id,
      fareId: fare.id,
      name: cast.name,
      description: policy?.description ?? null,
      cabinPieces: cast.cabinPieces,
      cabinWeightPerPiece: cast.cabinWeightPerPiece ?? null,
      checkInPieces: cast.checkInPieces,
      checkInWeightPerPiece: cast.checkInWeightPerPiece ?? null,
      priorityBaggage: values.priorityBaggage,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    }
  }

  return (
    <Formik initialValues={initial} validationSchema={baggageSchema} onSubmit={submit}>
      {({ isSubmitting, dirty }) => (
        <Form noValidate>
          <fieldset className="grid gap-x-5 gap-y-4 sm:grid-cols-2">
            <legend className="mb-3 text-xl font-extrabold">Baggage</legend>
            <Told fare={fare} missing={!policy} what="baggage policy">
              {policy &&
                `Travelers read: cabin bag ${bagsText(policy.cabinPieces, policy.cabinWeightPerPiece).toLowerCase()}, checked bag ${bagsText(
                  policy.checkInPieces,
                  policy.checkInWeightPerPiece,
                ).toLowerCase()}.`}
            </Told>
            <FormField name="name" label="Name of the policy" className="sm:col-span-2" />
            <FormField name="cabinPieces" label="Cabin bags" inputMode="numeric" maxLength={1} />
            <FormField name="cabinWeightPerPiece" label="Cabin bag, kg" optional hint="Most one bag may weigh" inputMode="decimal" />
            <FormField name="checkInPieces" label="Checked bags" inputMode="numeric" maxLength={1} />
            <FormField
              name="checkInWeightPerPiece"
              label="Checked bag, kg"
              optional
              hint="Most one bag may weigh"
              inputMode="decimal"
            />
            <Check name="priorityBaggage">Bags come out first</Check>
          </fieldset>
          <Outcome saving={saving} dirty={dirty} />
          <Actions
            label={policy ? 'Save baggage' : 'Add baggage'}
            busy={isSubmitting}
            removal={removal}
            onRemove={policy && (() => remove(policy.id))}
            what="baggage policy"
          />
        </Form>
      )}
    </Formik>
  )
}

/** What travelers are told now, or that this part is still missing. */
function Told({ fare, missing, what, children }) {
  return (
    <p className="text-muted text-[0.9375rem] sm:col-span-2">
      {missing ? `${fare.name} has no ${what} yet, so travelers are told nothing about it.` : children}
    </p>
  )
}

function Outcome({ saving, dirty }) {
  if (saving.error) {
    return (
      <Notice tone="error" className="mt-5">
        {errorMessage(saving.error)}
      </Notice>
    )
  }
  return saving.isSuccess && !dirty ? (
    <Notice tone="success" className="mt-5">
      Saved.
    </Notice>
  ) : null
}

function Actions({ label, busy, removal, onRemove, what }) {
  return (
    <div className="mt-5 flex flex-wrap gap-3">
      <Button type="submit" variant="secondary" busy={busy}>
        {label}
      </Button>
      {onRemove && (
        <Confirm
          title={`Remove the ${what}?`}
          text="Travelers are then told nothing about it for this fare."
          confirmLabel="Remove"
          cancelLabel="Keep it"
          busy={removal.isLoading}
          error={removal.error}
          onConfirm={onRemove}
        >
          <Button variant="quiet">Remove</Button>
        </Confirm>
      )}
    </div>
  )
}
