import { describe, expect, it } from 'vitest';
import { calcSavingsPercent, formatCents } from '../utils/money';

describe('money utils (integer cents)', () => {
  it('formats CNY and USD integer cents accurately without floating-point drift', () => {
    expect(formatCents(0)).toBe('¥0.00');
    expect(formatCents(99)).toBe('¥0.99');
    expect(formatCents(1500)).toBe('¥15.00');
    expect(formatCents(19800, 'cny')).toBe('¥198.00');
    expect(formatCents(-500, 'USD')).toBe('-$5.00');
    expect(formatCents(1234, 'EUR')).toBe('EUR 12.34');
  });

  it('computes discount percentage safely', () => {
    expect(calcSavingsPercent(3000, 1500)).toBe(50);
    expect(calcSavingsPercent(36000, 16800)).toBe(53);
    expect(calcSavingsPercent(1000, 1000)).toBe(0);
    expect(calcSavingsPercent(0, 500)).toBe(0);
  });
});
