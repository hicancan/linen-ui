import { readFile, mkdir, writeFile } from 'node:fs/promises';
import icons from './icons.json' with { type: 'json' };
import values from './values.json' with { type: 'json' };
import { variables } from './theme.mjs';

function kotlin(values, indent = '    ') {
  const lines = [];
  for (const [key, value] of Object.entries(values)) {
    if (typeof value === 'object') {
      const name = key[0].toUpperCase() + key.slice(1);
      lines.push(`${indent}object ${name} {`, kotlin(value, indent + '    '), indent + '}');
    } else if (typeof value === 'string') {
      const hex = value.slice(1);
      const argb = hex.length === 8 ? hex.slice(-2) + hex.slice(0, 6) : 'FF' + hex;
      lines.push(`${indent}val ${key} = androidx.compose.ui.graphics.Color(0x${argb}L)`);
    } else lines.push(`${indent}const val ${key} = ${value}`);
  }
  return lines.join('\n');
}
const android = new URL('../dist/android/', import.meta.url);
const web = new URL('../dist/web/', import.meta.url);
await Promise.all([mkdir(android, { recursive: true }), mkdir(web, { recursive: true })]);
const styles = (await Promise.all(['controls', 'selection'].map(name =>
  readFile(new URL(`../web/${name}.css`, import.meta.url), 'utf8')))).join('\n');
await writeFile(new URL('Linen.kt', android),
  `package dev.linen.ui\n\nobject Linen {\n${kotlin(values)}\n}\n`);
await writeFile(new URL('style.css', web), `@layer linen {\n${variables()}\n${styles}\n}\n`);
await writeFile(new URL('style.css.d.ts', web), 'export {};\n');
const glyphs = Object.entries(icons).map(([name, path]) => '        "' + name + '" to "' + path + '",');
await writeFile(new URL('LinenIcons.kt', android),
  'package dev.linen.ui\n\nobject LinenIcons {\n    val paths = mapOf(\n' + glyphs.join('\n') + '\n    )\n}\n');
