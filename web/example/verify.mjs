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
    await page.evaluate(() => {
      const outer = document.createElement('details');
      outer.innerHTML = '<summary>分组</summary><details><summary>联系人</summary>内容</details>';
      const button = document.createElement('button');
      button.className = 'linen-disclosure';
      button.textContent = '说明';
      button.ariaExpanded = 'false';
      button.onclick = () => { button.ariaExpanded = String(button.ariaExpanded !== 'true'); };
      document.body.append(outer, button);
    });
    const group = page.locator('summary').first();
    const state = node => node.evaluate(el => {
      const marker = getComputedStyle(el, '::after');
      return [getComputedStyle(el).listStyleType, marker.maskImage !== 'none', marker.transitionDuration, marker.transform];
    });
    const closed = ['none', true, '0s', 'none'];
    assert.deepEqual(await state(group), closed);
    await group.focus();
    await key('Enter');
    assert.equal(await group.evaluate(el => el.parentElement.open), true);
    assert.equal((await state(group))[3], 'matrix(0, 1, -1, 0, 0, 0)');
    assert.deepEqual(await state(page.locator('summary').last()), closed);
    await key('Space');
    assert.deepEqual(await state(group), closed);
    const custom = page.locator('.linen-disclosure');
    assert.deepEqual(await state(custom), closed);
    await custom.click();
    assert.equal((await state(custom))[3], 'matrix(0, 1, -1, 0, 0, 0)');
    await page.emulateMedia({ reducedMotion: 'no-preference' });
    assert.equal((await state(group))[2], '0.15s');
    assert.deepEqual(errors, []);
    await context.close();
    console.log(`${width} x ${height}: offline, arrows, input, cancel, focus, confirm and dark theme passed`);
  }
} finally {
  await browser.close();
}
