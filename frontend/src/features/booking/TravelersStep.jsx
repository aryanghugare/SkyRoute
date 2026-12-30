import { Field as FormikField, Form, Formik } from 'formik'
import { array, object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { SelectField } from '@/components/ui/SelectField'
import { COUNTRIES } from '@/lib/countries'
import { calendarDay, money } from '@/lib/format'
import { phone, ticketName } from '@/lib/validation'

import { FareFacts } from './FareFacts'

const schema = (international) =>
  object({
    travelers: array().of(
      object({
        firstName: ticketName('first name'),
        lastName: ticketName('last name'),
        dateOfBirth: string()
          .required('Enter the date of birth')
          .test('past', 'This date is in the future', (date) => !date || date < calendarDay())
          .test('real', 'Check the year', (date) => !date || date > '1900'),
        gender: string().required('Choose one'),
        nationality: international ? string().required('Choose the nationality') : string(),
        passportNumber: (international ? string().required('Enter the passport number') : string())
          .transform((value) => value?.replace(/\s/g, '').toUpperCase())
          .matches(/^([A-Z0-9]{6,20})?$/, '6 to 20 letters and digits'),
      }),
    ),
    contact: object({
      name: string().trim().required('Enter a name').max(100, 'At most 100 characters'),
      email: string().trim().required('Enter an email').email('Enter a valid email'),
      phone: phone().required('Enter a mobile number'),
    }),
  })

export function TravelersStep({ draft, fares, fareId, onFare, international, onDone }) {
  const rules = schema(international)
  return (
    <Formik
      initialValues={{ travelers: draft.travelers, contact: draft.contact }}
      validationSchema={rules}
      onSubmit={(values) => onDone(rules.cast(values))}
    >
      {({ values, submitCount, isValid }) => (
        <Form noValidate className="flex flex-col gap-10">
          {fares.length > 1 && <Fares fares={fares} fareId={fareId} onFare={onFare} />}
          {values.travelers.map((_, index) => (
            <fieldset key={index} className="grid gap-5 sm:grid-cols-2">
              <legend className="mb-4 text-xl font-extrabold">
                {values.travelers.length > 1 ? `Traveler ${index + 1}` : 'Traveler'}
              </legend>
              <FormField
                name={`travelers.${index}.firstName`}
                label="First name"
                hint="As in the passport or ID"
                autoComplete={index ? 'off' : 'given-name'}
              />
              <FormField
                name={`travelers.${index}.lastName`}
                label="Last name"
                autoComplete={index ? 'off' : 'family-name'}
              />
              <FormField
                name={`travelers.${index}.dateOfBirth`}
                label="Date of birth"
                type="date"
                max={calendarDay()}
                autoComplete={index ? 'off' : 'bday'}
              />
              <SelectField name={`travelers.${index}.gender`} label="Gender">
                <option value="" disabled>
                  Choose
                </option>
                <option value="FEMALE">Female</option>
                <option value="MALE">Male</option>
                <option value="OTHER">Other</option>
              </SelectField>
              {international && (
                <>
                  <SelectField name={`travelers.${index}.nationality`} label="Nationality">
                    <option value="" disabled>
                      Choose
                    </option>
                    {COUNTRIES.map(([code, name]) => (
                      <option key={code} value={code}>
                        {name}
                      </option>
                    ))}
                  </SelectField>
                  <FormField
                    name={`travelers.${index}.passportNumber`}
                    label="Passport number"
                    autoComplete="off"
                    inputClassName="uppercase"
                  />
                </>
              )}
              <label className="flex min-h-11 cursor-pointer items-center gap-3 sm:col-span-2">
                <FormikField
                  type="checkbox"
                  name={`travelers.${index}.wheelchair`}
                  className="accent-sky size-5 shrink-0"
                />
                Needs a wheelchair at the airport
              </label>
            </fieldset>
          ))}
          <fieldset className="grid gap-5 sm:grid-cols-2">
            <legend className="mb-4 text-xl font-extrabold">Contact</legend>
            <FormField name="contact.name" label="Full name" autoComplete="name" className="sm:col-span-2" />
            <FormField
              name="contact.email"
              label="Email"
              type="email"
              hint="The tickets are sent here"
              autoComplete="email"
            />
            <FormField
              name="contact.phone"
              label="Mobile number"
              type="tel"
              hint="With country code, e.g. +91 98765 43210"
              autoComplete="tel"
            />
          </fieldset>
          <div>
            {submitCount > 0 && !isValid && (
              <p role="alert" className="text-danger mb-3 font-bold">
                Some details are missing or wrong. They are marked above.
              </p>
            )}
            <Button type="submit" size="lg" className="max-sm:w-full">
              Continue to seats
            </Button>
          </div>
        </Form>
      )}
    </Formik>
  )
}

function Fares({ fares, fareId, onFare }) {
  return (
    <fieldset>
      <legend className="mb-4 text-xl font-extrabold">Fare</legend>
      <div className="grid gap-4 sm:grid-cols-2">
        {fares.map((fare) => (
          <label
            key={fare.id}
            className="border-control has-checked:border-sky has-checked:bg-sky-soft has-focus-visible:outline-sky flex cursor-pointer flex-col rounded-lg border-2 p-4 has-focus-visible:outline-3 has-focus-visible:outline-offset-2"
          >
            <span className="flex flex-wrap items-center justify-between gap-x-3">
              <span className="flex items-center gap-3 text-lg font-bold">
                <input
                  type="radio"
                  name="fare"
                  className="accent-sky size-5"
                  checked={fare.id === fareId}
                  onChange={() => onFare(fare.id)}
                />
                {fare.name}
              </span>
              <span className="font-data font-bold">{money(fare.totalPrice, fare.currency)}</span>
            </span>
            <FareFacts fare={fare} />
          </label>
        ))}
      </div>
    </fieldset>
  )
}
