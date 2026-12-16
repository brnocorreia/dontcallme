import type { Caller } from './store';

export const CALLERS = [
  { id: 'contact', number: '11900007788', isContact: true },
  { id: 'telemarketing', number: '03030001234', isContact: false },
  { id: 'courier', number: '11900004821', isContact: false },
  { id: 'hidden', number: null, isContact: false },
] as const satisfies readonly Caller[];

export type CallerId = (typeof CALLERS)[number]['id'];

export function formatNumber(number: string): string {
  return number.startsWith('0')
    ? number.replace(/^(\d{4})(\d{3})(\d+)$/, '$1 $2 $3')
    : number.replace(/^(\d{2})(\d{4,5})(\d{4})$/, '($1) $2-$3');
}
