import assert from 'node:assert/strict';
import { chromium } from 'playwright-core';
import { mkdir } from 'node:fs/promises';
import { resolve } from 'node:path';

const out = resolve(process.env.LINEN_CAPTURE ?? 'dist/screens');
await mkdir(out, { recursive: true });
const browser = await chromium.launch({ channel: process.env.LINEN_BROWSER ?? 'msedge', headless: true });
try {
  for (const [width, height] of [[360, 740], [840, 700], [1280, 800]]) {
    const viewport = { width, height };
    const context = await browser.newContext({ offline: true, viewport, reducedMotion: 'reduce', colorScheme: 'light',
      recordVideo: process.env.LINEN_RECORD ? { dir: out, size: viewport } : undefined });
    const page = await context.newPage();
    page.setDefaultTimeout(5000);
    const errors = [];
    page.on('pageerror', error => errors.push(error.message));
    page.on('request', req => { if (/^https?:/.test(req.url())) errors.push(req.url()); });
    await page.goto(new URL('../../dist/example/index.html', import.meta.url).href);
    await page.getByRole('heading', { name: '通讯录' }).waitFor();
    const key = word => page.keyboard.press(word);
    const button = name => page.getByRole('button', { name, exact: typeof name === 'string' });
    const focused = locator => locator.evaluate(element => element === document.activeElement);
    const person = button(/林溪/);
    assert(await person.evaluate(row => getComputedStyle(row).borderBlockStartWidth === '1px'));
    await page.screenshot({ path: resolve(out, `contacts-${width}.png`) });
    assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth));
    await key('Tab'); assert(await focused(button('深色')));
    await key('Tab'); await key('ArrowRight');
    assert(await focused(page.getByRole('tab', { name: '常用', selected: true })));
    assert.equal(await person.count(), 0);
    await key('Home'); await key('Tab');
    const search = page.getByRole('searchbox', { name: '查找联系人' });
    assert(await focused(search));
    await search.fill('林');
    await key('Tab'); assert(await focused(person));
    await key('Enter');
    const confirm = page.getByRole('dialog', { name: '加入常用联系人？' });
    await confirm.waitFor();
    assert(await focused(button('取消')));
    await key('Escape');
    await confirm.waitFor({ state: 'hidden' });
    assert(await focused(person));
    await key('Enter'); await confirm.waitFor();
    await key('Tab'); assert(await focused(button('加入')));
    await key('Enter');
    await page.getByRole('status').filter({ hasText: '已将林溪加入' }).waitFor();
    await search.fill('无匹配'); await button('清空搜索').click();
    await button('深色').click(); await person.click();
    await page.getByRole('dialog', { name: '移出常用联系人？' }).waitFor();
    await page.screenshot({ path: resolve(out, `confirm-${width}.png`) });
    await button('取消').click();
    assert.deepEqual(errors, []);
    await context.close();
    console.log(`${width} x ${height}: offline, arrows, input, cancel, focus, confirm and dark theme passed`);
  }
} finally {
  await browser.close();
}
