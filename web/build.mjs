import * as esbuild from 'esbuild';
import { copyFileSync, mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';

const test = process.argv.includes('--test');
const out = '../app/src/main/assets/web';

if (test) {
  const entryPoints = readdirSync('test').filter((f) => f.endsWith('.test.ts')).map((f) => `test/${f}`);
  await esbuild.build({ entryPoints, bundle: true, platform: 'node', format: 'esm', target: 'node20', outdir: 'dist-test', logLevel: 'warning' });
} else {
  mkdirSync(out, { recursive: true });
  await esbuild.build({
    entryPoints: ['src/viewer/main.ts'],
    bundle: true,
    platform: 'browser',
    format: 'iife',
    target: ['chrome66'],
    minify: true,
    outfile: `${out}/viewer.js`,
    legalComments: 'none',
    logLevel: 'info',
  });
  copyFileSync('static/viewer.html', `${out}/viewer.html`);
  // لوحات الألوان (P4.57) تُصنع من design/palettes.json (npm run design) وتُلحق بأنماط العارض
  writeFileSync(`${out}/viewer.css`, readFileSync('static/viewer.css', 'utf8') + '\n' + readFileSync('static/palettes.css', 'utf8'));
  // المعادلات والمخططات: تُحمَّل في الصفحة حين يحتاجها مستند فقط (ملفات محلية، لا شبكة)
  copyFileSync('node_modules/katex/dist/katex.min.js', `${out}/katex.min.js`);
  copyFileSync('node_modules/katex/dist/katex.min.css', `${out}/katex.min.css`);
  mkdirSync(`${out}/fonts`, { recursive: true });
  for (const f of readdirSync('node_modules/katex/dist/fonts').filter((f) => f.endsWith('.woff2'))) {
    copyFileSync(`node_modules/katex/dist/fonts/${f}`, `${out}/fonts/${f}`);
  }
  copyFileSync('node_modules/@mermaid-js/tiny/dist/mermaid.tiny.js', `${out}/mermaid.tiny.js`);
  // النسخة الكاملة: تُحمَّل بدل المصغّرة حين يحتاجها مخطط (خريطة ذهنية، معمارية، تخطيط ELK، معادلة في مخطط)
  copyFileSync('node_modules/mermaid/dist/mermaid.min.js', `${out}/mermaid.min.js`);
  // الرسوم البيانية (Plotly): جزء مسطّح وجزء ثلاثي الأبعاد، كلٌّ يُحمَّل حين يحتاجه رسم
  copyFileSync('node_modules/plotly.js-cartesian-dist-min/plotly-cartesian.min.js', `${out}/plotly-cartesian.min.js`);
  copyFileSync('node_modules/plotly.js-gl3d-dist-min/plotly-gl3d.min.js', `${out}/plotly-gl3d.min.js`);
  copyFileSync('node_modules/plotly.js-cartesian-dist-min/LICENSE', `${out}/plotly.LICENSE.txt`);
  // رخصتا المكتبتين (MIT) ترافقان نسختيهما في التطبيق
  copyFileSync('node_modules/katex/LICENSE', `${out}/katex.LICENSE.txt`);
  copyFileSync('node_modules/mermaid/LICENSE', `${out}/mermaid.LICENSE.txt`);
  copyFileSync('node_modules/mermaid/THIRD_PARTY_NOTICES', `${out}/mermaid.THIRD_PARTY_NOTICES.txt`);
  // ما في النسخة الكاملة وحدها: ELK (EPL-2.0) وCytoscape وتخطيطاته (MIT)، رخصها معها
  const only = ['elkjs/LICENSE.md', 'cytoscape/LICENSE', 'cytoscape-cose-bilkent/LICENSE', 'cytoscape-fcose/LICENSE', 'cose-base/LICENSE', 'layout-base/LICENSE'];
  writeFileSync(
    `${out}/mermaid.min.LICENSES.txt`,
    only.map((f) => `${f.split('/')[0]}\n${'='.repeat(f.split('/')[0].length)}\n\n${readFileSync(`node_modules/${f}`, 'utf8').trim()}\n`).join('\n\n'),
  );
}
