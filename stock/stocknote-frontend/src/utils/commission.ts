export const COMMISSION_RATE = 0.0001354
export const MIN_COMMISSION = 5
export const STAMP_TAX_RATE = 0.0005
export const OTHER_FEE = 0.12

export type Direction = 'BUY' | 'SELL'

export interface FeeBreakdown {
  commission: number
  stampTax: number
  otherFee: number
  total: number
}

function money(v: number): number {
  return Math.round(v * 100) / 100
}

export function calcFee(price: number | string | null | undefined,
                        quantity: number | string | null | undefined,
                        direction: Direction): FeeBreakdown {
  const amount = Number(price || 0) * Number(quantity || 0)
  if (amount <= 0) {
    return { commission: 0, stampTax: 0, otherFee: 0, total: 0 }
  }
  const commission = Math.max(money(amount * COMMISSION_RATE), MIN_COMMISSION)
  const stampTax = direction === 'SELL' ? money(amount * STAMP_TAX_RATE) : 0
  const otherFee = OTHER_FEE
  const total = money(commission + stampTax + otherFee)
  return { commission, stampTax, otherFee, total }
}

export function calcTotalFee(price: number | string | null | undefined,
                             quantity: number | string | null | undefined,
                             direction: Direction): number {
  return calcFee(price, quantity, direction).total
}

export function priceStep(price: number | string | null | undefined): number {
  return Number(price || 0) > 10 ? 1 : 0.1
}
