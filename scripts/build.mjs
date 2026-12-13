// Сглобява уеб частта на приложението в www/.
// WEB_VERSION (номер на билда) и native-version.txt се вграждат в app.js,
// за да може приложението да сравнява версията си с последното издание в GitHub.
import * as esbuild from 'esbuild';
import { readFileSync, mkdirSync, copyFileSync, writeFileSync } from 'node:fs';

const web = parseInt(process.env.WEB_VERSION || '0', 10);
const native = parseInt(readFileSync('native-version.txt', 'utf8').trim(), 10);

mkdirSync('www/fonts', { recursive: true });
const fonts = [
  ['manrope', 'cyrillic', [400, 500, 600, 700]],
  ['manrope', 'latin', [400, 500, 600, 700]],
];
for (const [fam, sub, ws] of fonts)
  for (const w of ws)
    copyFileSync(`node_modules/@fontsource/${fam}/files/${fam}-${sub}-${w}-normal.woff2`, `www/fonts/${fam}-${sub}-${w}.woff2`);
// Cormorant Garamond — серифът за заглавията и таймерите („Хартия и мъгла“)
for (const sub of ['cyrillic', 'latin']) {
  for (const w of [500, 600]) copyFileSync(`node_modules/@fontsource/cormorant-garamond/files/cormorant-garamond-${sub}-${w}-normal.woff2`, `www/fonts/cormorant-${sub}-${w}.woff2`);
  copyFileSync(`node_modules/@fontsource/cormorant-garamond/files/cormorant-garamond-${sub}-500-italic.woff2`, `www/fonts/cormorant-${sub}-500-italic.woff2`);
}

writeFileSync('www/version.json', JSON.stringify({ web, native }) + '\n');

const opts = {
  entryPoints: ['src/main.js'],
  bundle: true,
  minify: !process.argv.includes('--serve'),
  sourcemap: false,
  target: ['chrome90'],
  outfile: 'www/app.js',
  define: { __WEB_VERSION__: String(web), __NATIVE_VERSION__: String(native) },
  logLevel: 'info',
};

if (process.argv.includes('--serve')) {
  const ctx = await esbuild.context(opts);
  await ctx.watch();
  const { port } = await ctx.serve({ servedir: 'www', port: 8080 });
  console.log(`http://localhost:${port}`);
} else {
  await esbuild.build(opts);
  console.log(`web ${web} · native ${native}`);
}
