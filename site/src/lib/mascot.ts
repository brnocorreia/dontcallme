import { effects } from './effects';
import { asleepBody, awakeBody, mixRadii, radiiToPath } from './shapes';

export type Mood = 'asleep' | 'awake';

const MORPH_MS = 900;

/** Mola pouco amortecida: passa do ponto e volta, como no app. */
const spring = (seconds: number) =>
  1 - Math.exp(-7 * seconds) * (Math.cos(12.2 * seconds) + 0.57 * Math.sin(12.2 * seconds));

export class Mascot {
  private readonly body: SVGPathElement;
  private readonly squash: SVGGElement;
  private openness = 0;
  private frame = 0;
  private blinkTimer = 0;
  private peekTimer = 0;

  constructor(readonly svg: SVGSVGElement) {
    this.body = svg.querySelector('.body')!;
    this.squash = svg.querySelector('.squash')!;
    const rest = () => this.squash.classList.remove('poked');
    this.squash.addEventListener('animationend', rest);
    effects.onChange(rest);
  }

  setMood(mood: Mood): void {
    if (this.svg.dataset.mood === mood) return;
    this.svg.dataset.mood = mood;
    this.svg.classList.remove('peek');
    clearTimeout(this.blinkTimer);
    if (mood === 'awake') this.blinkLater();

    cancelAnimationFrame(this.frame);
    const from = this.openness;
    const to = mood === 'awake' ? 1 : 0;
    if (!effects.enabled) return this.draw(to);
    const start = performance.now();
    const step = (now: number) => {
      const elapsed = now - start;
      if (elapsed >= MORPH_MS) return this.draw(to);
      this.draw(from + (to - from) * spring(elapsed / 1000));
      this.frame = requestAnimationFrame(step);
    };
    this.frame = requestAnimationFrame(step);
  }

  poke(): void {
    this.squash.classList.remove('poked');
    void this.squash.getBoundingClientRect();
    if (effects.enabled) this.squash.classList.add('poked');
  }

  /** Abre um olho só, se estiver dormindo. */
  peek(): void {
    clearTimeout(this.peekTimer);
    this.svg.classList.add('peek');
    this.peekTimer = window.setTimeout(() => this.svg.classList.remove('peek'), 900);
  }

  lookAt(x: number, y: number): void {
    const box = this.svg.getBoundingClientRect();
    const dx = x - (box.left + box.width / 2);
    const dy = y - (box.top + box.height / 2);
    const reach = Math.max(box.width, Math.hypot(dx, dy));
    this.svg.style.setProperty('--look-x', `${((dx / reach) * 2.2).toFixed(2)}px`);
    this.svg.style.setProperty('--look-y', `${((dy / reach) * 1.8).toFixed(2)}px`);
  }

  private draw(openness: number): void {
    this.openness = openness;
    this.body.setAttribute('d', radiiToPath(mixRadii(asleepBody, awakeBody, openness)));
  }

  private blinkLater(): void {
    this.blinkTimer = window.setTimeout(
      () => {
        if (effects.enabled) this.svg.classList.add('blink');
        setTimeout(() => this.svg.classList.remove('blink'), 140);
        this.blinkLater();
      },
      1800 + Math.random() * 2400,
    );
  }
}
