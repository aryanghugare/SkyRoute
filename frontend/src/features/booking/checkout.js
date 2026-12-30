import { useInitiatePaymentMutation, useVerifyPaymentMutation } from './bookingApi'

const SCRIPT = 'https://checkout.razorpay.com/v1/checkout.js'
const UNREACHABLE = 'The payment window could not be loaded. Check your connection and try again.'

/** Loads Razorpay the first time somebody pays, not with every page. */
function loadRazorpay() {
  if (window.Razorpay) {
    return Promise.resolve()
  }
  return new Promise((resolve, reject) => {
    const script = document.createElement('script')
    script.src = SCRIPT
    script.onload = resolve
    script.onerror = () => {
      script.remove()
      reject({ data: { message: UNREACHABLE } })
    }
    document.head.append(script)
  })
}

/**
 * Opens the payment window. Resolves with Razorpay's signed answer, or null if the traveler closed it.
 * After a refused card the window stays open for another try, so that is not an end.
 */
function openWindow(payment, booking) {
  return new Promise((resolve) => {
    new window.Razorpay({
      key: payment.keyId,
      order_id: payment.razorpayOrderId,
      amount: Math.round(payment.amount * 100),
      currency: payment.currency,
      name: 'SkyRoute',
      description: `Booking ${booking.reference}`,
      prefill: { name: booking.contactName, email: booking.contactEmail, contact: booking.contactPhone },
      theme: { color: '#1b54c8' },
      handler: resolve,
      modal: { ondismiss: () => resolve(null) },
    }).open()
  })
}

/**
 * Both functions return how it ended, for the booking page:
 * { status: 'paid' } | { status: 'closed' } | { status: 'failed', message }
 * | { status: 'unverified', answer } = the traveler has paid, but SkyRoute does not know it yet.
 */
export function useCheckout() {
  const [initiate] = useInitiatePaymentMutation()
  const [verify] = useVerifyPaymentMutation()

  async function confirm(booking, answer) {
    const { error } = await verify({
      bookingId: booking.id,
      razorpayOrderId: answer.razorpay_order_id,
      razorpayPaymentId: answer.razorpay_payment_id,
      razorpaySignature: answer.razorpay_signature,
    })
    return error ? { status: 'unverified', answer } : { status: 'paid' }
  }

  async function pay(booking) {
    let answer
    try {
      const payment = await initiate(booking.id).unwrap()
      await loadRazorpay()
      answer = await openWindow(payment, booking)
    } catch (error) {
      return { status: 'failed', message: error?.data?.message ?? UNREACHABLE }
    }
    return answer ? confirm(booking, answer) : { status: 'closed' }
  }

  return { pay, confirm }
}
