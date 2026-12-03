// Изнася съдържанието (упражнения, текстове, обяснения, превод) от уеб версията
// в JSON за нативното приложение: native/app/src/main/assets/content.json
import { writeFileSync } from 'node:fs';
import * as C from '../src/content.js';
import { INFO } from '../src/info.js';
import { EN } from '../src/en.js';
const out = { ...C, INFO, EN: Object.fromEntries(EN) };
writeFileSync('native/app/src/main/assets/content.json', JSON.stringify(out));
console.log('content.json', Object.keys(out).join(', '));
