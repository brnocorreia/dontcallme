import { Mesh, Program, Renderer, Triangle, Vec2 } from 'ogl';
import { effects } from './effects';
import { fragment, vertex } from './waves.glsl';

const MAX_PIXELS = 1_500_000;
const MAX_DENSITY = 1.5;
const SLOW_FRAME_MS = 24;
/** Em telas de 120 Hz, desenha um quadro sim, outro não. */
const MIN_FRAME_MS = 10;
const SAMPLE_FRAMES = 40;
const QUIET_AREAS = 5;

interface Targets {
  canvas: HTMLCanvasElement;
  hero: HTMLElement;
  heroMascot: HTMLElement;
  phone: HTMLElement;
  phoneMascot: HTMLElement;
  /** Textos sobre as ondas: elas se calam em volta deles. */
  quiet: HTMLElement[];
  /** Fora destas áreas, nada é desenhado. */
  stages: HTMLElement[];
}

interface Box {
  x: number;
  y: number;
  halfWidth: number;
  halfHeight: number;
}

/** As ondas atrás da página. Um só canvas, que segue o mascote e depois o celular. */
export class WaveField {
  private renderer!: Renderer;
  private program!: Program;
  private mesh!: Mesh;
  private readonly visibleStages = new Set<Element>();
  private readonly boxes = new Map<HTMLElement, Box>();
  private width = 1;
  private height = 1;
  private density = MAX_DENSITY;
  private scale = 1;
  private samples: number[] = [];
  private reducedFrom: { density: number; average: number } | null = null;
  private adapted = false;
  private frame = 0;
  private lastFrame = 0;
  private lost = false;

  private awake = false;
  private wake = 0;
  private push = 0;
  private burst = 0;
  private frontProgress = 1;
  private ringing = false;
  private ring = 0;
  private speed = 0;
  private readonly pointer = new Vec2(-999, -999);
  private readonly pointerTarget = new Vec2(-999, -999);

  static create(targets: Targets): WaveField | null {
    const probe = document.createElement('canvas').getContext('webgl2');
    if (!probe) return null;
    probe.getExtension('WEBGL_lose_context')?.loseContext();
    try {
      return new WaveField(targets);
    } catch {
      return null;
    }
  }

  private build(): void {
    const { targets } = this;
    this.renderer = new Renderer({
      canvas: targets.canvas,
      dpr: 1,
      alpha: false,
      depth: false,
      antialias: false,
      powerPreference: 'low-power',
    });
    const { gl } = this.renderer;
    this.program = new Program(gl, {
      vertex,
      fragment,
      depthTest: false,
      uniforms: {
        uSize: { value: new Vec2() },
        uScale: { value: 1 },
        uTime: { value: 0 },
        uPhase: { value: 0 },
        uFocus: { value: new Vec2() },
        uRadius: { value: 100 },
        uBox: { value: new Vec2() },
        uBoxness: { value: 0 },
        uReach: { value: 600 },
        uSpacing: { value: 34 },
        uOrigin: { value: new Vec2() },
        uWake: { value: 0 },
        uPointer: { value: this.pointer },
        uPush: { value: 0 },
        uBurst: { value: 0 },
        uFront: { value: 0 },
        uRing: { value: 0 },
        uQuiet: { value: new Array(QUIET_AREAS * 4).fill(0) },
      },
    });
    if (!gl.getProgramParameter(this.program.program, gl.LINK_STATUS)) throw new Error('shader');
    this.mesh = new Mesh(gl, { geometry: new Triangle(gl), program: this.program });
    targets.canvas.removeAttribute('style');
  }

  private constructor(private readonly targets: Targets) {
    this.build();

    const visibility = new IntersectionObserver((entries) => {
      for (const { isIntersecting, target } of entries) {
        if (isIntersecting) this.visibleStages.add(target);
        else this.visibleStages.delete(target);
      }
      this.schedule();
    });
    targets.stages.forEach((stage) => visibility.observe(stage));

    const resize = new ResizeObserver(() => this.measure());
    resize.observe(document.body);
    [targets.canvas, targets.phone, ...targets.quiet].forEach((element) => resize.observe(element));
    document.addEventListener('visibilitychange', () => this.schedule());
    effects.onChange(() => this.schedule());

    const move = (x: number, y: number) => {
      if (this.push < 0.05) this.pointer.set(x, y);
      this.pointerTarget.set(x, y);
      this.push = Math.min(1, this.push + 0.14);
    };
    window.addEventListener('pointermove', (event) => move(event.clientX, event.clientY), { passive: true });
    window.addEventListener('touchmove', ({ touches }) => move(touches[0].clientX, touches[0].clientY), {
      passive: true,
    });

    // O Android pode descartar o contexto com a aba em segundo plano.
    targets.canvas.addEventListener('webglcontextlost', (event) => {
      event.preventDefault();
      this.lost = true;
      this.schedule();
    });
    targets.canvas.addEventListener('webglcontextrestored', () => {
      this.lost = false;
      this.build();
      this.measure();
      this.schedule();
    });
    this.measure();
  }

  setAwake(awake: boolean): void {
    this.awake = awake;
  }

  /** Uma ligação vem de fora em direção ao celular. */
  sendCall(): void {
    if (this.running) this.frontProgress = 0;
  }

  setRinging(ringing: boolean): void {
    this.ringing = ringing;
  }

  private get running(): boolean {
    return effects.enabled && !this.lost && !document.hidden && this.visibleStages.size > 0;
  }

  private schedule(): void {
    cancelAnimationFrame(this.frame);
    const root = document.documentElement;
    if (!this.running) {
      if (!document.hidden) delete root.dataset.field;
      return;
    }
    if (root.dataset.field !== 'live') {
      this.wake = this.awake ? 1 : 0;
      this.frontProgress = 1;
      this.burst = 0;
    }
    this.lastFrame = performance.now();
    this.frame = requestAnimationFrame(this.draw);
  }

  private measure(): void {
    const { canvas, heroMascot, phone, phoneMascot, quiet } = this.targets;
    this.width = canvas.clientWidth;
    this.height = canvas.clientHeight;
    for (const element of [heroMascot, phone, phoneMascot, ...quiet]) {
      const { left, top, width, height } = element.getBoundingClientRect();
      this.boxes.set(element, {
        x: left + width / 2,
        y: top + window.scrollY + height / 2,
        halfWidth: width / 2,
        halfHeight: height / 2,
      });
    }
    this.resize();
  }

  private resize(): void {
    const limit = Math.sqrt(MAX_PIXELS / (this.width * this.height));
    const scale = Math.min(window.devicePixelRatio, this.density, limit);
    this.scale = scale;
    const { canvas } = this.targets;
    this.renderer.dpr = scale;
    this.renderer.setSize(this.width, this.height);
    // O OGL fixa o tamanho no elemento, que deixaria de acompanhar a janela.
    canvas.removeAttribute('style');
    this.program.uniforms.uScale.value = scale;
    this.program.uniforms.uSize.value.set(canvas.width / scale, canvas.height / scale);
  }

  /** Um celular lento desenha menos pontos. Se isso não ajudar, o limite é outro, e a nitidez volta. */
  private adapt(elapsed: number): void {
    if (this.adapted || elapsed > 250) return;
    this.samples.push(elapsed);
    if (this.samples.length < SAMPLE_FRAMES) return;
    const average = this.samples.reduce((sum, value) => sum + value) / this.samples.length;
    this.samples = [];
    if (this.reducedFrom && average > this.reducedFrom.average * 0.92) {
      this.density = this.reducedFrom.density;
      this.adapted = true;
    } else if (average > SLOW_FRAME_MS) {
      this.reducedFrom = { density: this.scale, average };
      this.density = this.scale * 0.75;
    } else {
      return;
    }
    this.resize();
  }

  private readonly draw = (now: number) => {
    const elapsed = now - this.lastFrame;
    if (elapsed < MIN_FRAME_MS) {
      this.frame = requestAnimationFrame(this.draw);
      return;
    }
    this.lastFrame = now;
    this.adapt(elapsed);
    const seconds = Math.min(elapsed / 1000, 0.05);
    const ease = (rate: number) => 1 - Math.exp(-rate * seconds);
    const { uniforms } = this.program;
    const { hero, heroMascot, phone, phoneMascot, quiet } = this.targets;

    const scroll = window.scrollY;
    const mascotBox = this.boxes.get(heroMascot)!;
    const phoneBox = this.boxes.get(phone)!;
    const screenBox = this.boxes.get(phoneMascot)!;
    const toPhone = smooth((scroll - hero.offsetHeight * 0.3) / (hero.offsetHeight * 0.45));
    const mix = (from: number, to: number) => from + (to - from) * toPhone;

    uniforms.uFocus.value.set(mix(mascotBox.x, phoneBox.x), mix(mascotBox.y, phoneBox.y) - scroll);
    uniforms.uOrigin.value.set(mix(mascotBox.x, screenBox.x), mix(mascotBox.y, screenBox.y) - scroll);
    uniforms.uRadius.value = mascotBox.halfWidth * (22.5 / 34);
    uniforms.uBox.value.set(phoneBox.halfWidth, phoneBox.halfHeight);
    uniforms.uBoxness.value = toPhone;

    const diagonal = Math.hypot(this.width, this.height);
    const reach = diagonal * 0.37;
    uniforms.uReach.value = reach;
    uniforms.uSpacing.value = this.width < 700 ? 24 : 34;

    this.wake += ((this.awake ? 1 : 0) - this.wake) * ease(5);
    if (Math.abs((this.awake ? 1 : 0) - this.wake) < 0.002) this.wake = this.awake ? 1 : 0;
    uniforms.uWake.value = this.wake * diagonal * 1.15;

    this.pointer.lerp(this.pointerTarget, ease(9));
    this.push *= Math.exp(-1.1 * seconds);
    uniforms.uPush.value = this.push;

    this.frontProgress = Math.min(1, this.frontProgress + seconds / 0.85);
    this.burst += ((this.frontProgress < 1 ? 1 : 0) - this.burst) * ease(this.frontProgress < 1 ? 12 : 5);
    uniforms.uBurst.value = this.burst;
    uniforms.uFront.value = reach * 1.1 * (1 - this.frontProgress);

    this.ring += ((this.ringing ? 1 : 0) - this.ring) * ease(6);
    uniforms.uRing.value = this.ring;
    const speed = this.ringing ? -150 : this.awake ? 46 : 24;
    this.speed += (speed - this.speed) * ease(4);
    uniforms.uPhase.value += this.speed * seconds;
    uniforms.uTime.value += seconds;

    quiet.slice(0, QUIET_AREAS).forEach((element, index) => {
      const { x, y, halfWidth, halfHeight } = this.boxes.get(element)!;
      uniforms.uQuiet.value.splice(index * 4, 4, x, y - scroll, halfWidth, halfHeight);
    });

    this.renderer.render({ scene: this.mesh });
    document.documentElement.dataset.field = 'live';
    if (this.running) this.frame = requestAnimationFrame(this.draw);
  };
}

function smooth(value: number): number {
  const t = Math.min(1, Math.max(0, value));
  return t * t * (3 - 2 * t);
}
