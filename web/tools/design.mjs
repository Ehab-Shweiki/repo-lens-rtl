// يبني design-gen.ts (مكتبة ألوان Material تحتاج من يحلّ استيراداتها) ويشغّله. --check: يفشل إن تغيّر شيء.
import * as esbuild from 'esbuild';
import { pathToFileURL } from 'node:url';
const out = new URL('../dist-test/design-gen.mjs', import.meta.url);
await esbuild.build({ entryPoints: [new URL('design-gen.ts', import.meta.url).pathname], bundle: true, platform: 'node', format: 'esm', target: 'node20', outfile: out.pathname, logLevel: 'warning', banner: { js: '' } });
await import(pathToFileURL(out.pathname).href + `?${Date.now()}`);
