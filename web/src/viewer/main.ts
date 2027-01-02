/**
 * العارض داخل WebView: يجلب الملفات من المستودع عبر عناوين يعترضها التطبيق، ويعرضها
 * (Markdown منسّق، شيفرة ملوّنة، مقارنة منسّقة أو مقارنة شيفرة)، ويبلّغ التطبيق بالروابط والتمرير.
 */
import { createRenderer } from '../core/renderer';
import { renderDiff, DiffLayout, Granularity } from '../core/diff';
import { Direction, dominantDirection, stripFrontMatter } from '../core/rtl';
import { renderCode, renderCodeDiff } from '../core/code';
import { createComments } from './comments';
import { createNotes, NoteFilter, NotePlace } from './notes';
import { createTables, SavedWidths } from './tables';
import { enhance } from './rich';
import { createFind, FindQuery } from './find';
import { createChanges } from './changes';
import { buildExport, ExportRequest } from './export';
import { chunks } from '../core/export';
import { RICH_SELECTOR } from '../core/math';
import { TableFit } from '../core/tables';
import { encodePath, isMarkdown, LinkTarget, RepoIdentity, resolveLink, dirname, normalizePath } from '../core/paths';

type Kind = 'markdown' | 'code' | 'image' | 'binary' | 'mdDiff' | 'codeDiff';

export interface OpenRequest {
  token: number;
  kind: Kind;
  path: string;
  rev: string;
  /** للمقارنة: مسار الملف ونسخته في الجهة الأخرى. غيابهما يعني أن الملف مضاف. */
  basePath?: string;
  baseRev?: string;
  /** بادئة عناوين ملفات المستودع، مثل https://appassets.androidplatform.net/repo/<id> */
  rawBase: string;
  repo: RepoIdentity;
  direction: Direction;
  granularity: Granularity;
  style: {
    fontSize: number;
    lineHeight: number;
    fontFamily?: string;
    wrap: boolean;
    theme?: 'light' | 'dark';
    /** لوحة الألوان (P4.57): `paper` تغيّر خلفية الصفحة ونصها، والبقية لون الروابط وحده ([accent]). */
    palette?: string;
    /** لون الروابط #RRGGBB: اللون الأساسي لألوان الواجهة. */
    accent?: string;
    /** ملاءمة الجداول لعرض الشاشة: بلا، أو العرض نفسه، أو العرض مضروباً في tableFactor. */
    tableFit?: TableFit;
    tableFactor?: number;
    /** المقارنة: موحّدة، أو جنباً إلى جنب، أو تلقائياً (جنباً إلى جنب حين تكون الصفحة عريضة). */
    diffLayout?: 'auto' | 'inline' | 'split';
    /** المقارنة الموحّدة: الكلمات المتغيرة في السطر نفسه، أو القديم ثم الجديد تحته (P4.29). */
    diffInline?: 'line' | 'under';
    /** المحذوف في المقارنة بخط شطب فوق لونه (الأصل)، أو بلونه وحده (false، P4.32). */
    strike?: boolean;
  };
  /** عروض أعمدة ثبّتها المستخدم في جداول هذا الملف (بمضاعفات حجم الخط). */
  tableWidths?: SavedWidths;
  scrollY?: number;
  anchor?: string;
  line?: number;
  lineEnd?: number;
  /** بحث يُجرى فور العرض (فُتح الملف من نتيجة البحث في الملفات): يُختار تطابقه في السطر [line] أو بعده. */
  find?: FindQuery;
  labels: Record<string, string>;
  /** نص الصفحة حين لا تكون ملفاً في المستودع (Issue أو Pull Request): يُعرض بدل قراءة [path]. */
  text?: string;
}

/** قناة التطبيق: WebMessageListener (postMessage) المقيّدة بأصل الصفحة، أو JavascriptInterface (post) احتياطاً. */
interface BridgeApi {
  post?(json: string): void;
  postMessage?(json: string): void;
}

declare global {
  interface Window {
    Bridge?: BridgeApi;
    viewer: typeof api;
  }
}

const content = document.getElementById('content') as HTMLElement;
const userStyle = document.getElementById('user-style') as HTMLStyleElement;
let current: OpenRequest | undefined;
/** عرض الصفحة الذي تصير عنده المقارنة التلقائية جنباً إلى جنب (فئة النافذة الواسعة في Material). */
const SPLIT_MIN_WIDTH = 840;
/** ما عُرضت به المقارنة الحالية؛ undefined لغير المقارنات. */
let renderedSplit: boolean | undefined;
/** شكل المقارنة المعروضة (موحّدة في السطر أو تحته، أو جنباً إلى جنب)، لتصديرها بشكل آخر. */
let renderedLayout: DiffLayout | undefined;
/** ما تغيّر في المقارنة المعروضة، والنسخة التي تُفهم بها روابط المعروض (القديمة لملف محذوف). */
let shownStats: RenderResult['stats'];
let linkBase: { rev: string; path: string } | undefined;

function splitFor(req: OpenRequest): boolean {
  const l = req.style?.diffLayout;
  return l === 'split' || (l !== 'inline' && window.innerWidth >= SPLIT_MIN_WIDTH);
}

/** الشكل الذي تُرسم به مقارنة [req]: جنباً إلى جنب، وإلا الموحّد الذي اختاره المستخدم. */
function layoutFor(req: OpenRequest): DiffLayout {
  return splitFor(req) ? 'split' : req.style?.diffInline === 'under' ? 'under' : 'inline';
}
let suppressScrollReport = false;

function post(msg: Record<string, unknown>): void {
  const b = window.Bridge;
  const json = JSON.stringify(msg);
  if (b?.postMessage) b.postMessage(json);
  else b?.post?.(json);
}

const comments = createComments(content, post);
const notes = createNotes(content, post, () => comments.mode);
const changes = createChanges(content, { post });
const tables = createTables(content, { post, blocked: () => comments.mode, label: (k, f) => label(k, f) });

function rawUrl(rev: string, path: string): string {
  return `${current!.rawBase}/${encodeURIComponent(rev)}/${encodePath(path)}`;
}

async function fetchText(rev: string | undefined, path: string | undefined): Promise<string | undefined> {
  if (!rev || !path) return undefined;
  const res = await fetch(rawUrl(rev, path));
  if (res.status === 404) return undefined;
  if (!res.ok) throw new Error(`${res.status} ${res.statusText}`);
  return res.text();
}

function label(key: string, fallback: string): string {
  return current?.labels?.[key] ?? fallback;
}

function escapeHtml(s: string): string {
  return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

/** تحويل مسار صورة نسبي إلى عنوان ملف في المستودع بالنسخة المعروضة. */
function resolveResource(src: string, rev: string, path: string): string | undefined {
  if (/^(https?:|data:|blob:)/i.test(src) || src.startsWith('//')) return undefined;
  const t = resolveLink(src, path, current?.repo);
  if (t.kind !== 'repo') return undefined;
  return rawUrl(t.ref ?? rev, t.path);
}

function frontMatterHtml(text: string): string {
  const m = /^---\r?\n([\s\S]*?)\r?\n(?:---|\.\.\.)/.exec(text);
  if (!m) return '';
  return `<details class="front-matter" dir="ltr"><summary>${escapeHtml(label('frontMatter', 'Front matter'))}</summary><pre>${escapeHtml(m[1])}</pre></details>`;
}

function setStyle(s: OpenRequest['style']): void {
  applyStyle(s);
  tables.layout();
}

/** ألوان الواجهة في الصفحة (P4.57): لوحتها، ولون روابطها إن كان لوناً صحيحاً. */
export function applyPalette(palette?: string, accent?: string): void {
  const root = document.documentElement;
  if (palette && /^[a-z]+$/.test(palette)) root.dataset.palette = palette;
  else delete root.dataset.palette;
  if (accent && /^#[0-9a-fA-F]{6}$/.test(accent)) root.style.setProperty('--link', accent);
  else root.style.removeProperty('--link');
}

function applyStyle(s: OpenRequest['style']): void {
  const family = s.fontFamily ? `font-family:${String(s.fontFamily).replace(/[;{}<>]/g, '')};` : '';
  userStyle.textContent =
    `.markdown-body{font-size:${Number(s.fontSize) || 16}px;line-height:${Number(s.lineHeight) || 1.7};${family}}` +
    `.code{font-size:${Math.round((Number(s.fontSize) || 16) * 0.82)}px}`;
  document.body.classList.toggle('wrap', !!s.wrap);
  document.body.classList.toggle('no-strike', s.strike === false);
  document.documentElement.dataset.theme = s.theme === 'dark' ? 'dark' : 'light';
  applyPalette(s.palette, s.accent);
  tables.setFit(s.tableFit, s.tableFactor);
}

/**
 * يضع HTML في [el] (الصفحة نفسها، أو نسخة مخفية للتصدير) بعد إصلاح الصور النسبية (حتى داخل HTML
 * الخام) قبل أن يبدأ تحميلها.
 */
function mount(html: string, rev: string, path: string, el: HTMLElement = content): void {
  const tpl = document.createElement('template');
  tpl.innerHTML = html;
  tpl.content.querySelectorAll('img[src], source[srcset]').forEach((el) => {
    const attr = el.hasAttribute('src') ? 'src' : 'srcset';
    const src = el.getAttribute(attr)!;
    const r = resolveResource(src, rev, path);
    if (r) el.setAttribute(attr, r);
  });
  el.textContent = ''; // replaceChildren غير متاحة في WebView قبل Chrome 86
  el.appendChild(tpl.content);
  if (el === content) linkBase = { rev, path };
}

/** المستند المعروض (لا شكله): البحث داخله يبقى إن أُعيد عرضه هو نفسه (إعداد تغيّر)، ويُمحى إن فُتح غيره. */
const docKey = (r: OpenRequest): string => [r.kind, r.path, r.rev, r.basePath ?? '', r.baseRev ?? ''].join('\u0000');
let shownDoc = '';

async function open(req: OpenRequest): Promise<void> {
  const sameDoc = docKey(req) === shownDoc;
  shownDoc = docKey(req);
  if (!sameDoc) finder.clear();
  current = req;
  changes.reset();
  shownStats = undefined;
  linkBase = { rev: req.rev, path: req.path };
  comments.reset();
  notes.reset();
  tables.setDocument({ kind: req.kind, path: req.path, widths: req.tableWidths });
  applyStyle(req.style);
  document.body.dataset.kind = req.kind;
  try {
    const result = await render(req);
    if (current !== req) return; // طلب أحدث سبقه
    await drawRich(req);
    if (current !== req) return;
    shownStats = result.stats;
    post({ type: 'rendered', token: req.token, ...result });
    restorePosition(req);
    if (req.find?.query) finder.find(req.find, req.line);
    else finder.reapply();
    changes.refresh();
  } catch (e) {
    if (current !== req) return;
    content.innerHTML = `<div class="notice error">${escapeHtml(String((e as Error)?.message ?? e))}</div>`;
    post({ type: 'error', token: req.token, message: String((e as Error)?.message ?? e) });
  }
}

/**
 * المعادلات والمخططات تُرسم قبل إبلاغ التطبيق واستعادة الموضع (فلا يتغيّر طول المستند بعدها)،
 * ثم تُلاءَم الجداول. إن طال الرسم (أول تحميل لـ Mermaid على هاتف بطيء) لا يُنتظر أكثر من 4 ثوانٍ.
 */
async function drawRich(req: OpenRequest): Promise<void> {
  if (!content.classList.contains('markdown-body') || !content.querySelector(RICH_SELECTOR)) {
    tables.layout();
    return;
  }
  const theme = req.style?.theme === 'dark' ? 'dark' : 'light';
  const drawn = enhance(content, theme, () => current === req, label).then(() => {
    if (current === req) tables.layout();
    return true;
  });
  const done = await Promise.race([drawn, new Promise<boolean>((r) => setTimeout(() => r(false), 4000))]);
  if (!done) tables.layout();
}

interface RenderResult {
  dir?: 'rtl' | 'ltr';
  dirSource?: 'auto' | 'frontmatter' | 'manual';
  stats?: { added: number; removed: number; modified: number };
  missing?: boolean;
  layout?: DiffLayout;
}

/**
 * يرسم [req] في [el]: الصفحة نفسها، أو عنصر مخفي يُصدَّر منه المستند بشكل مقارنة آخر ([layout]) دون
 * أن يتغيّر ما يراه المستخدم.
 */
async function render(req: OpenRequest, el: HTMLElement = content, layout: DiffLayout = layoutFor(req)): Promise<RenderResult> {
  const split = layout === 'split';
  const md = createRenderer({
    allowHtml: true,
    resolveResource: (src) => resolveResource(src, req.rev, req.path),
  });
  const shown = el.id === 'content'; // الصفحة نفسها، لا نسخة التصدير
  const content = el; // ما يلي يكتب في [el]
  content.className = '';
  if (shown) {
    const diff = req.kind === 'mdDiff' || req.kind === 'codeDiff';
    renderedSplit = diff ? split : undefined;
    renderedLayout = diff ? layout : undefined;
  }

  if (req.kind === 'image') {
    content.className = 'image-view';
    content.innerHTML = `<img src="${escapeHtml(rawUrl(req.rev, req.path))}" alt="">`;
    return {};
  }
  if (req.kind === 'binary') {
    content.innerHTML = `<div class="notice">${escapeHtml(label('binary', 'Binary file'))}</div>`;
    return {};
  }

  if (req.kind === 'markdown' || req.kind === 'mdDiff') {
    const [text, base] = await Promise.all([
      req.text !== undefined ? Promise.resolve(req.text) : fetchText(req.rev, req.path),
      req.kind === 'mdDiff' ? fetchText(req.baseRev, req.basePath ?? req.path) : Promise.resolve(undefined),
    ]);
    if (text === undefined && req.kind === 'markdown') return missing(content);
    const newText = text ?? '';
    const { body, frontMatter } = stripFrontMatter(newText);
    let mode: Direction = req.direction;
    let dirSource: RenderResult['dirSource'] = mode === 'auto' ? 'auto' : 'manual';
    if (frontMatter.dir) {
      mode = frontMatter.dir;
      dirSource = 'frontmatter';
    }
    const dir = mode === 'auto' ? dominantDirection(body.trim() ? body : stripFrontMatter(base ?? '').body) : mode;
    content.className = 'markdown-body';
    content.setAttribute('dir', dir);
    if (shown) {
      comments.setSource(body);
      notes.setSource(body);
    }
    if (req.kind === 'markdown') {
      mount(frontMatterHtml(newText) + md.render(body, { direction: mode }), req.rev, req.path, content);
      return { dir, dirSource };
    }
    const oldBody = stripFrontMatter(base ?? '').body;
    const { html, stats } = renderDiff(md, oldBody, body, { direction: mode }, req.granularity, layout);
    content.classList.add('diff-mode');
    if (split) content.classList.add('sbs-mode');
    // ملف محذوف: تظهر نسخته القديمة كلها محذوفة، وصوره تُحمَّل من تلك النسخة
    const deleted = text === undefined;
    // تغيّر المصدر ولم يتغيّر ما يُرى (عنوان رابط، التفاف أسطر): لا علامة، وسطر يقول لماذا (P4.46)
    const unseenOnly = !!stats.unseen && !stats.added && !stats.removed && !stats.modified;
    const banner = deleted
      ? noticeHtml('fileDeleted', 'File deleted')
      : base === undefined
        ? noticeHtml('fileAdded', 'New file')
        : unseenOnly
          ? noticeHtml('unseenOnly', 'Nothing shown changed: only link addresses or line breaks did')
          : '';
    mount(banner + html, deleted ? req.baseRev! : req.rev, deleted ? req.basePath ?? req.path : req.path, content);
    return { dir, dirSource, stats, layout };
  }

  // ملفات الشيفرة والنصوص
  if (req.kind === 'code') {
    const text = await fetchText(req.rev, req.path);
    if (text === undefined) return missing(content);
    content.className = 'code-view';
    content.innerHTML = text.length > 2_000_000 ? `<pre class="plain" dir="ltr">${escapeHtml(text)}</pre>` : renderCode(text, req.path);
    return {};
  }

  const [text, base] = await Promise.all([fetchText(req.rev, req.path), fetchText(req.baseRev, req.basePath ?? req.path)]);
  const { html, stats } = renderCodeDiff(base ?? '', text ?? '', req.path, {
    labels: { folded: (n) => label('folded', '{n} unchanged lines').replace('{n}', String(n)) },
    split,
  });
  content.className = split ? 'code-view diff-mode sbs-mode' : 'code-view diff-mode';
  const banner = text === undefined ? noticeHtml('fileDeleted', 'File deleted') : base === undefined ? noticeHtml('fileAdded', 'New file') : '';
  content.innerHTML = banner + html;
  return { stats, layout };
}

function noticeHtml(key: string, fallback: string): string {
  return `<div class="notice">${escapeHtml(label(key, fallback))}</div>`;
}

function missing(el: HTMLElement): RenderResult {
  el.className = '';
  el.innerHTML = noticeHtml('missing', 'File not found in this version');
  return { missing: true };
}

// ───────── المواضع والتمرير ─────────

function elementForLine(line: number): HTMLElement | undefined {
  let best: HTMLElement | undefined;
  for (const el of Array.from(content.querySelectorAll<HTMLElement>('[data-line]'))) {
    const l = Number(el.dataset.line);
    if (l <= line) best = el;
    else break;
  }
  return best;
}

function scrollToAnchor(anchor: string): boolean {
  const el = document.getElementById(anchor) ?? document.getElementById(anchor.toLowerCase());
  if (!el) return false;
  el.scrollIntoView({ block: 'start' });
  flash(el);
  return true;
}

function highlightLines(line: number, lineEnd?: number): void {
  content.querySelectorAll('.line-hl').forEach((e) => e.classList.remove('line-hl'));
  const end = lineEnd ?? line;
  let first: HTMLElement | undefined;
  for (let l = line; l <= end; l++) {
    const row = document.getElementById(`L${l}`);
    if (row) {
      row.classList.add('line-hl');
      first ??= row;
    }
  }
  const target = first ?? elementForLine(line - 1);
  target?.scrollIntoView({ block: 'center' });
}

/**
 * موضع يُعاد إليه بعد اكتمال رسم الصفحة: المعادلات والمخططات والصور تُرسم بعد العرض فيطول ما قبل الموضع،
 * فيُعاد التمرير إليه كلما تغيّر طول الصفحة، حتى يلمس المستخدم الصفحة أو تمضي مدة (P4.27).
 */
let pendingY: number | undefined;
let pendingUntil = 0;
const PENDING_MS = 8000;

function keepPending(): void {
  if (pendingY === undefined) return;
  if (Date.now() > pendingUntil) {
    pendingY = undefined;
    return;
  }
  if (Math.abs(window.scrollY - pendingY) > 1) window.scrollTo(0, pendingY);
}

function dropPending(): void {
  pendingY = undefined;
}

if (typeof ResizeObserver !== 'undefined') new ResizeObserver(keepPending).observe(content);
for (const e of ['touchstart', 'wheel', 'keydown', 'mousedown']) window.addEventListener(e, dropPending, { passive: true, capture: true });

function restorePosition(req: OpenRequest): void {
  suppressScrollReport = true;
  pendingY = undefined;
  if (typeof req.scrollY === 'number' && req.scrollY > 0) {
    window.scrollTo(0, req.scrollY);
    pendingY = req.scrollY;
    pendingUntil = Date.now() + PENDING_MS;
  } else if (req.anchor) scrollToAnchor(req.anchor);
  else if (typeof req.line === 'number') highlightLines(req.line, req.lineEnd);
  else window.scrollTo(0, 0);
  setTimeout(() => (suppressScrollReport = false), 150);
}

/**
 * المقارنة التلقائية: حين يعبر عرض الصفحة الحد (تدوير الجهاز، تغيير حجم النافذة) يُعاد عرضها
 * بالشكل الآخر، ويبقى الموضع نفسه نسبةً إلى طول المستند. لا يُعاد العرض في وضع التعليق،
 * لأن إعادة العرض تُخرج منه والتطبيق لا يعلم.
 */
let relayoutTimer: number | undefined;
window.addEventListener('resize', () => {
  clearTimeout(relayoutTimer);
  relayoutTimer = window.setTimeout(async () => {
    const req = current;
    if (!req || renderedSplit === undefined || comments.mode || splitFor(req) === renderedSplit) return;
    const room = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    const at = window.scrollY / room;
    const again: OpenRequest = { ...req, scrollY: undefined, anchor: undefined, line: undefined, lineEnd: undefined };
    await open(again);
    if (current === again) window.scrollTo(0, at * Math.max(0, document.documentElement.scrollHeight - window.innerHeight));
  }, 200);
});

let scrollTimer: number | undefined;
window.addEventListener(
  'scroll',
  () => {
    if (suppressScrollReport) return;
    clearTimeout(scrollTimer);
    scrollTimer = window.setTimeout(() => post({ type: 'scroll', y: Math.round(window.scrollY) }), 120);
  },
  { passive: true },
);

function flash(el: Element): void {
  el.classList.remove('flash');
  void (el as HTMLElement).offsetWidth;
  el.classList.add('flash');
}

/**
 * الانتقال إلى التغيير التالي/السابق: الكلمات التي تغيّرت نفسها، لا كتلتها كلها ([createChanges]).
 * يعيد ترتيب التغيير الحالي وعدد التغييرات، ويبلّغهما التطبيق برسالة change.
 */
function gotoChange(delta: number): { index: number; total: number } {
  return changes.go(delta);
}

// ───────── التفاعل ─────────

function targetFor(a: HTMLAnchorElement): LinkTarget | undefined {
  if (!current) return undefined;
  const href = a.getAttribute('href') ?? '';
  return resolveLink(href, current.path, current.repo);
}

document.addEventListener('click', (e) => {
  const el = e.target as Element;
  // شارة تعليق، أو اختيار كتلة في وضع التعليق: لا يُتبع رابط ولا يُفتح طيّ
  if (comments.tapBadge(el) || comments.tap(el, e.ctrlKey || e.metaKey) || notes.tap(el)) {
    e.preventDefault();
    return;
  }
  // لمسة في غير ملاحظة تُطفئ إبراز عبارات الملاحظة الملموسة قبلها
  notes.focus([]);
  const fold = el.closest?.('tr.fold') as HTMLElement | null;
  if (fold) {
    content.querySelectorAll(`.f${fold.dataset.fold}`).forEach((r) => r.classList.remove('folded'));
    fold.remove();
    return;
  }
  const a = el.closest?.('a[href]') as HTMLAnchorElement | null;
  if (!a) return;
  e.preventDefault();
  const t = targetFor(a);
  if (!t || t.kind === 'ignore') return;
  if (t.kind === 'anchor') {
    if (!scrollToAnchor(t.anchor)) post({ type: 'brokenAnchor', anchor: t.anchor });
    return;
  }
  if (t.kind === 'repo' && t.path === current!.path && !t.ref && t.line !== undefined && current!.kind === 'code') {
    highlightLines(t.line, t.lineEnd);
    return;
  }
  // Ctrl+نقرة (أو ⌘ في ماك): في تبويب جديد، كالمتصفح (يقرؤه سطح المكتب)
  post({ type: 'link', target: t, newTab: e.ctrlKey || e.metaKey });
});

// زرّا الفأرة الجانبيان (4 و5): رجوع وتقدّم في التبويب، كالمتصفح (P5.10). Chromium لا يرجع في صفحة العارض نفسها
document.addEventListener('mousedown', (e) => {
  if (e.button === 3 || e.button === 4) e.preventDefault();
});
document.addEventListener('mouseup', (e) => {
  if (e.button !== 3 && e.button !== 4) return;
  e.preventDefault();
  post({ type: 'history', delta: e.button === 3 ? -1 : 1 });
});

// نقرة الزر الأوسط على رابط: في تبويب جديد، كالمتصفح
document.addEventListener('auxclick', (e) => {
  if (e.button !== 1 || comments.mode) return;
  const a = (e.target as Element).closest?.('a[href]') as HTMLAnchorElement | null;
  if (!a) return;
  e.preventDefault();
  const t = targetFor(a);
  if (!t || t.kind === 'ignore' || t.kind === 'anchor') return;
  post({ type: 'link', target: t, newTab: true });
});

// الضغط المطوّل على رابط (والنقر الأيمن): قائمة أفعاله في التطبيق. x وy موضع النقر في الصفحة، لتُفتح القائمة عنده
let longPressTimer: number | undefined;
let longPressFired = false;
function longPress(a: HTMLAnchorElement, x?: number, y?: number): void {
  if (comments.mode) return;
  const t = targetFor(a);
  if (!t || t.kind === 'ignore' || t.kind === 'anchor') return;
  longPressFired = true;
  post({ type: 'link', target: t, newTab: true, longPress: true, x, y });
}
document.addEventListener('contextmenu', (e) => {
  const a = (e.target as Element).closest?.('a[href]') as HTMLAnchorElement | null;
  if (!a) return;
  e.preventDefault();
  clearTimeout(longPressTimer);
  if (!longPressFired) longPress(a, e.clientX, e.clientY);
  // النقر الأيمن بالفأرة لا تتبعه نقرة تُلغى كما تتبع الضغطَ المطوّل باللمس
  if ((e as PointerEvent).pointerType === 'mouse') longPressFired = false;
});
document.addEventListener(
  'touchstart',
  (e) => {
    longPressFired = false;
    const a = (e.target as Element).closest?.('a[href]') as HTMLAnchorElement | null;
    if (!a) return;
    longPressTimer = window.setTimeout(() => longPress(a), 550);
  },
  { passive: true },
);
for (const ev of ['touchend', 'touchmove', 'touchcancel']) {
  document.addEventListener(ev, () => clearTimeout(longPressTimer), { passive: true });
}
document.addEventListener(
  'click',
  (e) => {
    if (longPressFired) {
      e.stopImmediatePropagation();
      e.preventDefault();
      longPressFired = false;
    }
  },
  true,
);

// ───────── البحث داخل المستند ─────────
const finder = createFind(content, { post });

/** Ctrl+F (أو ⌘F) يطلب من التطبيق فتح شريط البحث؛ F3 وShift+F3 ينتقلان بين التطابقات؛ Escape يغلقه. */
document.addEventListener('keydown', (e) => {
  if ((e.ctrlKey || e.metaKey) && !e.altKey && e.key.toLowerCase() === 'f') {
    e.preventDefault();
    post({ type: 'findOpen' });
  } else if (e.key === 'F3' && finder.active) {
    e.preventDefault();
    finder.step(e.shiftKey ? -1 : 1);
  } else if (e.key === 'Escape' && finder.active && !tables._active()) {
    post({ type: 'findClose' });
  } else if (e.key === 'F7' && !e.ctrlKey && !e.altKey && !e.metaKey && document.body.dataset.kind?.endsWith('Diff')) {
    // F7 وShift+F7: التغيير التالي والسابق في المقارنة، كما في محررات الشيفرة
    e.preventDefault();
    changes.go(e.shiftKey ? -1 : 1);
  }
});

// ───────── ملفات تُسحب إلى العارض (P4.51) ─────────
// ملف يُفلت على العارض لا يُفتح في الصفحة نفسها (يذهب العارض): يُبلَّغ التطبيق، وهو يعرف مساراته من Chromium
function hasFiles(e: DragEvent): boolean {
  return Array.from(e.dataTransfer?.types ?? []).includes('Files');
}
document.addEventListener('dragover', (e) => {
  if (!hasFiles(e)) return;
  e.preventDefault();
  if (e.dataTransfer) e.dataTransfer.dropEffect = 'copy';
});
document.addEventListener('drop', (e) => {
  if (!hasFiles(e)) return;
  e.preventDefault();
  post({ type: 'filesDropped' });
});

/** أجزاء الصفحة المصدَّرة: رسائل الجسر تبقى صغيرة مهما كبرت الصفحة بصورها. */
const EXPORT_CHUNK = 256 * 1024;

/**
 * يصدّر المعروض صفحةً واحدة ويرسلها إلى التطبيق أجزاءً ({type:'export', id, index, count, data})،
 * أو سبب الفشل ({type:'exportError', id, message}).
 */
async function exportPage(id: number, req: ExportRequest): Promise<void> {
  let other: HTMLElement | undefined;
  try {
    const shown = current;
    if (!shown || !linkBase) throw new Error('nothing shown');
    let source = content;
    let stats = shownStats;
    // مقارنة تُصدَّر بالشكل الآخر: تُرسم في نسخة مخفية، والمعروض لا يتغيّر
    const layout = req.layout;
    // الشيفرة سطراً بسطر في الشكلين الموحّدين، فلا تُرسم من جديد بينهما
    const same = layout === renderedLayout || (shown.kind === 'codeDiff' && layout !== 'split' && renderedLayout !== 'split');
    if (layout !== undefined && renderedLayout !== undefined && !same) {
      const split = layout === 'split';
      other = document.createElement('div');
      other.setAttribute('aria-hidden', 'true');
      other.style.cssText = `position:absolute;left:-20000px;top:0;visibility:hidden;width:${split ? Math.max(1000, content.clientWidth) : content.clientWidth}px`;
      document.body.appendChild(other);
      const result = await render(shown, other, layout);
      if (current !== shown) throw new Error('another document was opened');
      const theme = shown.style?.theme === 'dark' ? 'dark' : 'light';
      if (other.classList.contains('markdown-body') && other.querySelector(RICH_SELECTOR)) {
        await Promise.race([enhance(other, theme, () => current === shown, label), new Promise((r) => setTimeout(r, 8000))]);
      }
      source = other;
      stats = result.stats;
    }
    const html = await buildExport(
      {
        content: source,
        path: linkBase.path,
        rev: linkBase.rev,
        repo: shown.repo,
        theme: shown.style?.theme === 'dark' ? 'dark' : 'light',
        userCss: userStyle.textContent ?? '',
        stats,
      },
      req,
    );
    const parts = chunks(html, EXPORT_CHUNK);
    parts.forEach((data, index) => post({ type: 'export', id, index, count: parts.length, data }));
  } catch (e) {
    post({ type: 'exportError', id, message: String((e as Error)?.message ?? e) });
  } finally {
    other?.remove();
  }
}

/**
 * لا ملف معروض (سطح المكتب قبل إضافة مستودع أو اختيار ملف، P5.10): خلفية السمة المختارة ونصّ [text] في الوسط، بدل
 * صفحة بيضاء في الوضع الداكن. العارض نافذة أصلية فوق الواجهة، فلا يظهر نصّ يُرسم تحته.
 */
function placeholder(text: string, theme?: string, palette?: string): void {
  shownDoc = '';
  changes.reset();
  finder.clear();
  comments.reset();
  notes.reset();
  document.documentElement.dataset.theme = theme === 'dark' ? 'dark' : 'light';
  if (palette !== undefined) applyPalette(palette);
  document.body.dataset.kind = 'empty';
  content.textContent = '';
  const p = document.createElement('div');
  p.className = 'placeholder';
  p.dir = 'auto';
  p.textContent = text;
  content.appendChild(p);
}

const api = {
  open,
  placeholder,
  exportPage,
  find: (q: FindQuery, near?: number, scroll?: boolean) => finder.find(q, near, scroll ?? true),
  findStep: (delta: number) => finder.step(delta),
  findClear: () => finder.clear(),
  gotoChange,
  _changes: () => changes._stops(),
  scrollToAnchor,
  setStyle,
  setCommentMode: (on: boolean) => {
    tables.end();
    comments.setMode(on);
  },
  setComments: comments.setComments,
  extendSelection: comments.extendSelection,
  addSelection: comments.addSelection,
  undoAdd: comments.undoAdd,
  removeElement: comments.removeElement,
  clearSelection: comments.clearSelection,
  setNotes: (list: NotePlace[], filter?: NoteFilter) => notes.setNotes(list, filter),
  holdNoteSelection: (key?: string) => notes.hold(key),
  dropNoteSelection: notes.drop,
  releaseNoteSelection: notes.release,
  focusNotes: notes.focus,
  revealNote: (id: string) => {
    dropPending();
    return notes.reveal(id);
  },
  clearNoteSelection: notes.clearSelection,
  scrollY: () => Math.round(window.scrollY),
  _tableEditing: tables._active,
  // للاختبار والتشخيص
  _resolve: (href: string, path: string) => resolveLink(href, path, current?.repo),
  _isMarkdown: isMarkdown,
  _norm: (p: string) => normalizePath(p),
  _dirname: dirname,
};
window.viewer = api;
post({ type: 'ready' });
