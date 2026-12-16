import test from 'node:test';
import assert from 'node:assert/strict';
import { fitBands } from '../dist/web/Bands.js';

test('a short mark borrows only empty space and leaves its neighbours exact', () => {
  const [end, top] = fitBands([{ start: 36, end: 92 }, { start: 4, end: 14 }], 92, 16, 28);
  assert.deepEqual(end, { start: 36, end: 92, mode: 'regular' });
  assert.deepEqual(top, { start: 0, end: 25, mode: 'compact' });
});

test('crowded, overlapping and covered bands do not grow through one another', () => {
  const bands = [
    { start: 4, end: 7 }, { start: 11, end: 13 },
    { start: 70, end: 100, labelEnd: 73 }, { start: 73, end: 100 },
    { start: 80, end: 94, labelStart: 80, labelEnd: 80 },
  ];
  const rows = fitBands(bands, 100, 16, 32);
  assert.deepEqual(rows.map(row => row.mode), ['marker', 'compact', 'layered', 'regular', 'covered']);
  assert.equal(rows[0].end, rows[1].start);
  assert.equal(rows[2].end, 100);
});
