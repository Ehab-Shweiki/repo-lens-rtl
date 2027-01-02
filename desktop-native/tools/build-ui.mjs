// واجهة التطبيق في dist/ كما يقدّمها Tauri: الصفحة وأنماطها، وui/main.ts مجمَّعاً، وألوان design/tokens.json
// متغيّراتِ CSS، والعارض نفسه الذي يبنيه web/build.mjs لأندرويد (app/src/main/assets/web) في dist/viewer.
// يُشغَّل قبل كل بناء (beforeBuildCommand في tauri.conf.json)، وبعد `npm run build` في web/.
import { build } from 'esbuild';
import { cpSync, existsSync, mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(dirname(fileURLToPath(import.meta.url)));
const root = dirname(here);
const dist = join(here, 'dist');
const viewer = join(root, 'app/src/main/assets/web');

if (!existsSync(join(viewer, 'viewer.html'))) {
  console.error(`no viewer at ${viewer}: run "npm ci && npm run build" in web/ first`);
  process.exit(1);
}
rmSync(dist, { recursive: true, force: true });
mkdirSync(dist, { recursive: true });
cpSync(viewer, join(dist, 'viewer'), { recursive: true });
for (const f of ['index.html', 'app.css']) cpSync(join(here, 'ui', f), join(dist, f));
writeFileSync(join(dist, 'tokens.css'), tokensCss(JSON.parse(readFileSync(join(root, 'design/tokens.json'), 'utf8'))));
await build({
  entryPoints: [join(here, 'ui/main.ts')],
  bundle: true,
  format: 'esm',
  target: 'es2022',
  minify: true,
  outfile: join(dist, 'main.js'),
  legalComments: 'none',
});
console.log(`ui: ${dist}`);

/** كل لوحة بوضعيها متغيّراتٍ على html[data-palette][data-theme]، بأسماء أدوار Material 3 (--md-primary...). */
function tokensCss(tokens) {
  const kebab = (s) => s.replace(/[A-Z]/g, (c) => '-' + c.toLowerCase());
  const out = ['/* من design/tokens.json، يولّده tools/build-ui.mjs: لا يُعدَّل يدوياً */'];
  for (const p of tokens.palettes) {
    for (const mode of ['light', 'dark']) {
      const vars = Object.entries(p[mode]).map(([k, v]) => `  --md-${kebab(k)}: ${v};`).join('\n');
      out.push(`html[data-palette="${p.id}"][data-theme="${mode}"] {\n${vars}\n}`);
    }
  }
  return out.join('\n') + '\n';
}
