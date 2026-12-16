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

test('parallel tracks keep one centre and one mode with and without a neighbour on the grid', () => {
  for (const height of [12, 20.8, 28, 36, 64]) {
    const band = { start: height * .31, end: height * .68 };
    const fit = (...others) => fitBands([band, ...others], 300, 14, 32, [height])[0];
    const row = fit();
    assert.deepEqual(row, fit({ start: height, end: 250 }));
    assert(Math.abs(row.start + row.end - band.start - band.end) < 1e-9);
    assert(row.start >= 0 && row.end < height);
    assert.equal(row.mode, height === 12 ? 'marker' : height === 64 ? 'regular' : 'compact');
  }
});

test('a close neighbour limits growth without moving the label, even across a guide', () => {
  const bands = [{ start: 8, end: 18 }, { start: 20, end: 26 }];
  const rows = fitBands(bands, 80, 14, 32, [10, 60]);
  assert.deepEqual(rows, [{ start: 7, end: 19, mode: 'marker' }, { start: 19, end: 27, mode: 'marker' }]);
  assert.deepEqual(fitBands([{ start: 0, end: 8 }], 20, 14, 32, [])[0], { start: 0, end: 8, mode: 'marker' });
});
