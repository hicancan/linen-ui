import test from 'node:test';
import assert from 'node:assert/strict';
import { createElement as el } from 'react';
import { renderToStaticMarkup as render } from 'react-dom/server';
import { Tabs, Choice, Button, Field, Switch, Confirm, Notice } from '../dist/web/index.js';
import { theme, variables } from '../tokens/theme.mjs';

function brightness(hex) {
  const channels = hex.slice(1).match(/../g).map(s => parseInt(s, 16) / 255)
    .map(v => v <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4);
  return .2126 * channels[0] + .7152 * channels[1] + .0722 * channels[2];
}

test('readable labels, state colours and primary actions on both surfaces', () => {
  for (const colors of Object.values(theme().color)) {
    const pairs = ['ink', 'muted', 'faint', 'brand', 'success', 'warning', 'danger'].flatMap(
      key => [['paper', key], ['surface', key]]);
    for (const [a,b] of [...pairs, ['brand','onBrand'], ['brandContainer','onBrandContainer']]) {
      const [x,y] = [brightness(colors[a]), brightness(colors[b])].sort((l,r) => l-r);
      assert((y + .05)/(x + .05) >= 4.5, `${a} / ${b}${colors[b]}`);
    }
  }
});

test('themes only override authored leaves', () => {
  const sample = theme({ color: { light: { brand: '#104883' } } });
  assert.equal(sample.color.dark.brand, theme().color.dark.brand);
  assert.notEqual(sample.color.light.brand, theme().color.light.brand);
  assert.match(variables(sample), /--brand: #104883;/);
});

test('one reachable choice, even if the selected item was disabled', () => {
  for (const component of [Tabs, Choice]) {
    const html = render(el(component,{ items:[{key:'a',label:'A',disabled:true},{key:'b',label:'B'}], selected:'a', label:'Pick', onSelect(){} }));
    assert.equal(html.match(/tabindex="0"/gi)?.length,1);
    assert.match(html,/tabIndex="0"[^>]*>B/i);
  }
});

test('button, field, switch and dialog expose their operations and errors', () => {
  const busy = render(el(Button,{busy:true},'Save'));
  assert.match(busy,/aria-busy="true"/); assert.match(busy,/disabled/);
  const error = render(el(Field,{id:'name',label:'Name',error:'Choose one'}));
  assert.match(error,/aria-describedby="name-detail"/); assert.match(error,/id="name-detail"/);
  assert.match(render(el(Notice,{tone:'error'},'Offline')),/role="alert"/);
  assert.match(render(el(Switch,{checked:true,label:'Only favorites'})),/aria-checked="true"/);
  assert.match(render(el(Confirm,{title:'Save?',accept:'Save',cancel:'Cancel'})),/<dialog .*aria-labelledby=/);
});
