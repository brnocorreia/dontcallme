import type { Pause } from './pause';
import { isPaused } from './pause';

/** A mesma ordem de CallDecision.kt. No app, os contatos são resolvidos antes, pelo Android. */
export const RULES = ['contact', 'emergency', 'allowed', 'paused', 'offHours', 'return'] as const;

export type Rule = (typeof RULES)[number];
export type BlockReason = 'unknown' | 'hidden';

export type Decision = { rings: true; reason: Rule } | { rings: false; reason: BlockReason };

const EMERGENCY = new Set(['190', '192', '193']);

export interface Situation {
  /** Só dígitos, com DDD. Nulo quando o número é oculto. */
  number: string | null;
  isContact: boolean;
  allowed: ReadonlySet<string>;
  pause: Pause | null;
  offHours: boolean;
  isReturn: boolean;
  now: number;
}

export function decideCall(call: Situation): Decision {
  const { number } = call;
  if (call.isContact) return { rings: true, reason: 'contact' };
  if (number !== null && EMERGENCY.has(number)) return { rings: true, reason: 'emergency' };
  if (number !== null && call.allowed.has(number)) return { rings: true, reason: 'allowed' };
  if (isPaused(call.pause, call.now)) return { rings: true, reason: 'paused' };
  if (call.offHours) return { rings: true, reason: 'offHours' };
  if (number === null) return { rings: false, reason: 'hidden' };
  if (call.isReturn) return { rings: true, reason: 'return' };
  return { rings: false, reason: 'unknown' };
}
