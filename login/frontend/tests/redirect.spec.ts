import { describe, expect, it } from 'vitest';
import { getSafeRedirect } from '@/utils/redirect';

describe('getSafeRedirect', () => {
  it('accepts an internal path', () => {
    expect(getSafeRedirect('?redirect=%2Fdashboard%3Ftab%3D1')).toBe('/dashboard?tab=1');
  });

  it.each([
    '?redirect=https%3A%2F%2Fevil.example',
    '?redirect=%2F%2Fevil.example',
    '?redirect=%252F%252Fevil.example',
    '',
  ])('rejects unsafe redirects: %s', (search) => {
    expect(getSafeRedirect(search)).toBe('/');
  });
});
