import type { Texts } from '../i18n/pt';
import { startDay } from './day';
import { startDemo } from './demo';
import { $, $$ } from './dom';
import { effects } from './effects';
import { WaveField } from './field';
import { Mascot } from './mascot';
import { pageBetween } from './paging';
import { startRoutines } from './routines';
import { sound } from './sound';
import { getState, pauseFor, resume, subscribe } from './store';

const texts: Texts = JSON.parse($('#texts').textContent!);
const root = document.documentElement;

const heroMascot = new Mascot($<SVGSVGElement>('[data-poke] [data-mascot]'));
const phoneMascot = new Mascot($<SVGSVGElement>('[data-phone] [data-mascot]'));
const poke = $('[data-poke]');

const field = WaveField.create({
  canvas: $<HTMLCanvasElement>('[data-waves]'),
  hero: $('[data-hero]'),
  heroMascot: $('[data-hero-mascot]'),
  phone: $('[data-phone-slot]'),
  phoneMascot: $('[data-phone-mascot]'),
  quiet: $$('[data-quiet]'),
  stages: $$('[data-stage]'),
});

poke.addEventListener('click', () => {
  heroMascot.poke();
  if (getState().pause) resume();
  else pauseFor('untilResumed');
});
poke.addEventListener('pointerenter', () => heroMascot.peek());

window.addEventListener(
  'pointermove',
  ({ clientX, clientY }) => {
    if (!effects.enabled || !getState().pause) return;
    heroMascot.lookAt(clientX, clientY);
    phoneMascot.lookAt(clientX, clientY);
  },
  { passive: true },
);

subscribe((state, previous) => {
  const mood = state.pause ? 'awake' : 'asleep';
  root.dataset.mood = mood;
  heroMascot.setMood(mood);
  phoneMascot.setMood(mood);
  field?.setAwake(mood === 'awake');
  $('[data-status]').textContent = state.pause ? texts.hero.awake : texts.status.asleep;
  $('[data-poke-hint]').textContent = state.pause ? texts.hero.pokeAgain : texts.hero.poke;
  $<HTMLMetaElement>('meta[name="theme-color"]').content = state.pause ? '#FFC84F' : '#123F30';

  if (Boolean(state.pause) !== Boolean(previous.pause)) state.pause ? sound.wake() : sound.sleep();
  if (state.call === previous.call) return;
  field?.setRinging(state.call.phase === 'ringing');
  if (state.call.phase === 'checking') field?.sendCall();
  if (state.call.phase === 'blocked') {
    phoneMascot.peek();
    sound.hush();
  }
  if (state.call.phase === 'ringing') sound.startRinging();
  else sound.stopRinging();
});

const soundToggle = $('[data-sound-toggle]');
soundToggle.addEventListener('click', () => {
  const on = sound.toggle();
  if (on && getState().call.phase === 'ringing') sound.startRinging();
  soundToggle.classList.toggle('off', !on);
  $('[data-label]', soundToggle).textContent = on ? texts.header.soundOn : texts.header.soundOff;
});

const effectsToggle = $('[data-effects-toggle]');
const showEffects = () => {
  effectsToggle.classList.toggle('off', !effects.enabled);
  $('[data-label]', effectsToggle).textContent = effects.enabled ? texts.header.effectsOn : texts.header.effectsOff;
};
effectsToggle.addEventListener('click', effects.toggle);
effects.onChange(showEffects);
showEffects();

const offscreen = new IntersectionObserver((entries) => {
  entries.forEach(({ target, isIntersecting }) => target.classList.toggle('offscreen', !isIntersecting));
}, { rootMargin: '-1px' });
$$('[data-stage], [data-scene]').forEach((scene) => offscreen.observe(scene));

$('[data-try]').addEventListener('click', (event) => {
  if (!effects.enabled) return;
  event.preventDefault();
  $('#demo').focus({ preventScroll: true });
  $('#demo').scrollIntoView({ behavior: 'smooth' });
});

startDemo(texts);
startRoutines(texts);
pageBetween($('[data-hero]'), $('#demo'));
pageBetween($('#demo'), $('[data-day]'));
startDay(texts);
