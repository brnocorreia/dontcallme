import { gsap } from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { effects } from './effects';

/**
 * Uma rolagem curta já leva à outra seção, no sentido do movimento. O trecho livre de uma seção mais
 * alta que a tela continua rolando normalmente.
 */
export function pageBetween(current: HTMLElement, next: HTMLElement): void {
  gsap.registerPlugin(ScrollTrigger);
  const top = (element: HTMLElement) => element.getBoundingClientRect().top + window.scrollY;

  const trigger = ScrollTrigger.create({
    start: () => Math.max(0, top(current) + current.offsetHeight - window.innerHeight),
    end: () => top(next),
    snap: {
      snapTo: [0, 1],
      directional: true,
      delay: 0.04,
      duration: { min: 0.45, max: 0.8 },
      ease: 'power2.inOut',
      inertia: false,
    },
  });

  const apply = () => (effects.enabled ? trigger.enable() : trigger.disable());
  effects.onChange(apply);
  apply();
  void document.fonts.ready.then(() => ScrollTrigger.refresh());
}
