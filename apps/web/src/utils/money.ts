/**
 * Format integer cents to currency string without floating-point arithmetic.
 */
export function formatCents(cents: number, currency = 'CNY'): string {
  const safeCents = Math.trunc(Number.isFinite(cents) ? cents : 0);
  const sign = safeCents < 0 ? '-' : '';
  const absCents = Math.abs(safeCents);
  const major = Math.floor(absCents / 100);
  const minor = absCents % 100;

  const upperCurrency = currency.toUpperCase();
  let symbol = `${upperCurrency} `;
  if (upperCurrency === 'CNY') {
    symbol = '¥';
  } else if (upperCurrency === 'USD') {
    symbol = '$';
  }

  return `${sign}${symbol}${major}.${String(minor).padStart(2, '0')}`;
}

export function calcSavingsPercent(listPriceCents: number, displayPriceCents: number): number {
  if (listPriceCents <= 0 || displayPriceCents >= listPriceCents) {
    return 0;
  }
  return Math.round(((listPriceCents - displayPriceCents) * 100) / listPriceCents);
}
