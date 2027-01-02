// واجهة RepoLens RTL على ويندوز (Tauri 2، P6.1): شريط علوي وعارض web/ في إطار من أصل الصفحة نفسه.
// العارض لا يتغيّر (ADR-0018): يأخذ الطلب نفسه الذي يرسله أندرويد (window.viewer.open)، ويرسل رسائله إلى
// window.Bridge.postMessage في إطاره، وهي هنا دالة من هذه الصفحة.
import { invoke } from '@tauri-apps/api/core';
import { open as chooseFolder } from '@tauri-apps/plugin-dialog';
import tokens from '../../design/tokens.json';

type Lang = 'ar' | 'en';
type Theme = 'light' | 'dark';

interface Opened {
  id: string;
  name: string;
  git: boolean;
  rev: string;
  branch?: string | null;
  summary?: string | null;
  readme?: string | null;
  text?: string | null;
  origin?: string | null;
  readMs: number;
  rawBase: string;
}

interface Smoke {
  folder: string;
  out: string;
  holdMs: number;
  netLog?: string | null;
}

interface ViewerWindow extends Window {
  viewer?: { open(req: unknown): void };
  Bridge?: { postMessage(json: string): void };
}

const TEXT = {
  open: { ar: 'فتح مجلد', en: 'Open folder' },
  light: { ar: 'فاتح', en: 'Light' },
  dark: { ar: 'داكن', en: 'Dark' },
  otherLang: { ar: 'English', en: 'العربية' },
  colors: { ar: 'الألوان', en: 'Colours' },
  empty: {
    ar: 'افتح مجلداً فيه مستودع git ليُعرض README آخر commit فيه، من اليمين إلى اليسار.',
    en: 'Open a folder holding a git repository to show the README of its last commit, right to left.',
  },
  noReadme: { ar: 'لا README في هذا المجلد.', en: 'This folder has no README.' },
  plain: { ar: 'مجلد عادي، من القرص', en: 'A plain folder, from the disk' },
  failed: { ar: 'تعذّر فتح المجلد: ', en: 'The folder could not be opened: ' },
} satisfies Record<string, Record<Lang, string>>;

/** نصوص العارض (LABEL_KEYS في core)، كما يضعها تطبيق سطح المكتب الحالي. */
const LABELS: Record<Lang, Record<string, string>> = {
  ar: {
    frontMatter: 'ترويسة الملف',
    binary: 'ملف ثنائي لا يمكن عرضه.',
    fileAdded: 'ملف جديد',
    fileDeleted: 'حُذف هذا الملف',
    unseenOnly: 'لم يتغيّر شيء مما يظهر: تغيّرت عناوين روابط أو مواضع انكسار الأسطر فقط',
    missing: 'الملف غير موجود في هذه النسخة.',
    folded: '{n} سطراً دون تغيير',
    colNarrower: 'أضيق',
    colWider: 'أعرض',
    colAuto: 'تلقائي',
    colAutoHint: 'يعود العمود ليتبع الجدول',
    tableReset: 'إعادة الجدول',
    done: 'تم',
    diagramError: 'تعذّر رسم المخطط',
    chartError: 'تعذّر رسم الرسم البياني',
    chartTouch: 'المس لتدوير الرسم',
  },
  en: {
    frontMatter: 'Front matter',
    binary: 'Binary file — cannot be displayed.',
    fileAdded: 'New file',
    fileDeleted: 'This file was deleted',
    unseenOnly: 'Nothing shown changed: only link addresses or line breaks did',
    missing: 'The file does not exist in this version.',
    folded: '{n} unchanged lines',
    colNarrower: 'Narrower',
    colWider: 'Wider',
    colAuto: 'Auto',
    colAutoHint: 'This column follows the table again',
    tableReset: 'Reset table',
    done: 'Done',
    diagramError: 'The diagram could not be drawn',
    chartError: 'The chart could not be drawn',
    chartTouch: 'Tap to rotate the chart',
  },
};

const $ = <T extends HTMLElement>(id: string) => document.getElementById(id) as T;
const frame = $<HTMLIFrameElement>('viewer');
const palettes = tokens.palettes;

const stored = (key: string) => localStorage.getItem(`repolens.${key}`);
const store = (key: string, value: string) => localStorage.setItem(`repolens.${key}`, value);

let lang: Lang = stored('lang') === 'en' ? 'en' : 'ar';
let theme: Theme = (stored('theme') as Theme | null) ?? (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light');
let palette = palettes.some((p) => p.id === stored('palette')) ? stored('palette')! : 'blue';
let shown: Opened | undefined;
let token = 0;
let smoke: Smoke | null = null;
let probing = false;

const t = (key: keyof typeof TEXT) => TEXT[key][lang];

function accent(): string {
  const p = palettes.find((x) => x.id === palette) ?? palettes[0];
  return p[theme].primary;
}

function applyChrome(): void {
  const html = document.documentElement;
  html.lang = lang;
  html.dir = lang === 'ar' ? 'rtl' : 'ltr';
  html.dataset.theme = theme;
  html.dataset.palette = palette;
  $('open').textContent = t('open');
  $('theme').textContent = theme === 'dark' ? t('light') : t('dark');
  $('lang').textContent = t('otherLang');
  const select = $<HTMLSelectElement>('palette');
  select.setAttribute('aria-label', t('colors'));
  select.replaceChildren(
    ...palettes.map((p) => {
      const o = document.createElement('option');
      o.value = p.id;
      o.textContent = p[lang];
      o.selected = p.id === palette;
      return o;
    }),
  );
  $('emptyText').textContent = shown && !shown.text ? t('noReadme') : t('empty');
  $('subtitle').textContent = shown ? subtitle(shown) : '';
  $('title').textContent = shown ? shown.name : 'RepoLens RTL';
  document.title = shown ? `${shown.name} - RepoLens RTL` : 'RepoLens RTL';
}

function subtitle(o: Opened): string {
  if (!o.git) return t('plain');
  return [o.branch, o.rev ? o.rev.slice(0, 7) : '', o.summary, o.readme].filter(Boolean).join(' · ');
}

function viewerWindow(): ViewerWindow | null {
  return frame.contentWindow as ViewerWindow | null;
}

/** يرسم README المفتوح في العارض بالإعدادات الحالية (اللغة والسمة واللوحة). */
function draw(): void {
  const w = viewerWindow();
  if (!shown?.text || !w?.viewer) return;
  frame.hidden = false;
  $('empty').hidden = true;
  token += 1;
  w.viewer.open({
    token,
    kind: 'markdown',
    path: shown.readme,
    rev: shown.rev,
    rawBase: shown.rawBase,
    repo: { name: shown.name },
    direction: 'auto',
    granularity: 'word',
    style: {
      fontSize: 16,
      lineHeight: 1.7,
      wrap: false,
      theme,
      palette,
      accent: accent(),
      tableFit: 'screen',
      tableFactor: 1.5,
      diffLayout: 'auto',
      diffInline: 'line',
      strike: true,
    },
    labels: LABELS[lang],
    scrollY: 0,
    text: shown.text,
  });
}

async function openFolder(path: string): Promise<void> {
  const error = $('error');
  try {
    shown = await invoke<Opened>('open_folder', { path });
    error.hidden = true;
    store('folder', path);
  } catch (e) {
    error.textContent = t('failed') + String(e);
    error.hidden = false;
    if (smoke) await finishSmoke({ error: String(e) });
    return;
  }
  applyChrome();
  if (shown.text) draw();
  else {
    frame.hidden = true;
    $('empty').hidden = false;
    if (smoke) await finishSmoke({ error: 'no README', opened: shown.name });
  }
}

/** رسائل العارض: «rendered» بعد كل رسم؛ وفي الفحص الآلي يُقاس ما رُسم. */
async function onViewerMessage(json: string): Promise<void> {
  const msg = JSON.parse(json) as { type: string; token?: number; message?: string };
  if (!smoke || probing) return;
  if (msg.type === 'error') await finishSmoke({ error: msg.message ?? 'viewer error' });
  if (msg.type === 'rendered' && msg.token === token) {
    probing = true;
    const drawnMs = await invoke<number>('elapsed_ms');
    const probe = await probeViewer();
    await finishSmoke({ probe, firstDrawnMs: drawnMs, readMs: shown?.readMs, lang, theme, palette, userAgent: navigator.userAgent });
  }
}

/** ما يفحصه تطبيق سطح المكتب الحالي (Smoke.kt): الاتجاه والعرض والعناوين والجداول، بعد أن تكتمل المخططات والصور. */
async function probeViewer(): Promise<Record<string, unknown>> {
  const w = viewerWindow()!;
  const doc = frame.contentDocument!;
  const c = doc.getElementById('content')!;
  const pending = () => {
    let n = 0;
    c.querySelectorAll('.mermaid-block').forEach((b) => {
      if (!b.querySelector('.mermaid-svg,.mermaid-error') && !b.classList.contains('mermaid-failed')) n++;
    });
    c.querySelectorAll('img').forEach((i) => {
      if (!i.complete) n++;
    });
    return n;
  };
  const t0 = Date.now();
  while (pending() > 0 && Date.now() - t0 < 8000) await new Promise((r) => setTimeout(r, 200));
  const imgs = Array.from(c.querySelectorAll('img'));
  return {
    direction: w.getComputedStyle(c).direction,
    headings: c.querySelectorAll('h1,h2,h3').length,
    tables: c.querySelectorAll('table').length,
    katex: c.querySelectorAll('.katex').length,
    mermaid: c.querySelectorAll('.mermaid-svg svg').length,
    images: imgs.length,
    brokenImages: imgs.filter((i) => i.complete && i.naturalWidth === 0).length,
    width: w.innerWidth,
    firstHeading: (c.querySelector('h1,h2')?.textContent ?? '').trim(),
    text: c.innerText.slice(0, 120),
  };
}

async function finishSmoke(report: Record<string, unknown>): Promise<void> {
  await invoke('smoke_done', { report: JSON.stringify(report) });
}

/** العارض جاهز بعد تحميل إطاره: يُعطى جسره، ثم يُفتح المجلد إن كان فحصاً أو فُتح من قبل. */
function viewerReady(): Promise<void> {
  return new Promise((resolve) => {
    const ready = () => {
      const w = viewerWindow();
      if (!w?.viewer) return false;
      w.Bridge = { postMessage: (json: string) => void onViewerMessage(json) };
      resolve();
      return true;
    };
    if (!ready()) frame.addEventListener('load', () => void ready(), { once: true });
  });
}

$('open').addEventListener('click', async () => {
  const picked = await chooseFolder({ directory: true, multiple: false });
  if (typeof picked === 'string') await openFolder(picked);
});
$('theme').addEventListener('click', () => {
  theme = theme === 'dark' ? 'light' : 'dark';
  store('theme', theme);
  applyChrome();
  draw();
});
$('lang').addEventListener('click', () => {
  lang = lang === 'ar' ? 'en' : 'ar';
  store('lang', lang);
  applyChrome();
  draw();
});
$<HTMLSelectElement>('palette').addEventListener('change', (e) => {
  palette = (e.target as HTMLSelectElement).value;
  store('palette', palette);
  applyChrome();
  draw();
});

applyChrome();
smoke = await invoke<Smoke | null>('smoke_args');
await viewerReady();
const start = smoke?.folder ?? stored('folder');
if (start) await openFolder(start);
