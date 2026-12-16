/** Efeitos visuais: começam desligados para quem usa movimento reduzido, e um botão os alterna. */
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)');
const listeners = new Set<(enabled: boolean) => void>();

function set(enabled: boolean): void {
  if (effects.enabled === enabled) return;
  effects.enabled = enabled;
  document.documentElement.dataset.effects = enabled ? 'on' : 'off';
  listeners.forEach((listener) => listener(enabled));
}

export const effects = {
  enabled: !reduced.matches,
  toggle: () => set(!effects.enabled),
  onChange: (listener: (enabled: boolean) => void) => void listeners.add(listener),
};

document.documentElement.dataset.effects = effects.enabled ? 'on' : 'off';
reduced.addEventListener('change', () => set(!reduced.matches));
