import test from 'node:test';
import assert from 'node:assert/strict';
import { createElement as el } from 'react';
import { renderToStaticMarkup as render } from 'react-dom/server';
import { Row, Pagination, Picker, StatusView, PageHeader, Tabs, Choice, ToggleGroup, TextFilter, TextPicker, LineIcon, Button, Field, SelectField, TextareaField, Switch, Confirm, Notice, SegmentedProgress } from '../dist/web/index.js';
import { theme, variables } from '../tokens/theme.mjs';

test('pagination keeps the selected page and identifies both actions before measuring the column', () => {
  const pager = (page, pageCount, disabled = false) => render(el(Pagination,
    { page, pageCount, disabled, label: 'Results', previousLabel: 'Previous', nextLabel: 'Next', onPage() {} }));
  assert.equal(pager(1, 0), '');
  assert.equal(pager(1, 1), '');
  for (const page of [1, 214, 9999]) {
    const markup = pager(page, 9999);
    assert.match(markup, /<nav [^>]*aria-label="Results"/);
    assert.match(markup, new RegExp('aria-current="page"[^>]*>' + page + '<'));
    assert.equal(/aria-label="Previous"[^>]*disabled/.test(markup), page === 1);
    assert.equal(/aria-label="Next"[^>]*disabled/.test(markup), page === 9999);
    assert.equal(pager(page, 9999, true).match(/disabled=""/g).length, 3);
  }
});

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
  for (const component of [Tabs, Choice, TextFilter]) {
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

test('header slots are optional and option notes do not change selection or keyboard navigation', () => {
  const title = render(el(PageHeader, { title: 'Inbox' }));
  assert.equal(title.match(/<h1>/g).length, 1);
  assert.doesNotMatch(title, /linen-(?:scope|actions|header-navigation|utilities|subtitle)/);
  const scope = el(Choice, { label:'Team', items:[
    {key:'a', label:'First', note:'Home'}, {key:'b', label:'Second', disabledReason:'Read only'}
  ], selected:'a', onSelect() {} });
  const complete = render(el(PageHeader, { title: 'Inbox', scope, toolbar: 'Previous', actions: 'New' }));
  assert.match(complete, /aria-checked="true"[^>]*>First<small>Home/);
  assert.match(complete, /disabled=""[^>]*>Second<small>Read only/);
  assert.equal(complete.match(/tabindex="0"/gi).length,1);
  assert.equal(complete.match(/Previous/g).length,1);
});

test('input errors keep hints, external instructions and form fields', () => {
  for(const component of [Field, TextareaField, SelectField]){
    const html = render(el(component,{ id:'name', label:'Name', hint:'As shown', error:'Try again',
      'aria-describedby':'external', required:true }));
    assert.match(html,/aria-describedby="external name-hint name-detail"/);
    assert.match(html,/aria-invalid="true"/);
    assert.match(html,/id="name-hint"/);
    assert.match(html,/id="name-detail" role="alert"/);
    assert.match(html,/for="name"/);
    assert.match(html,/required=""/);
  }
});

test('line icons stay decorative and progress reports numeric and text alternatives', () => {
  assert.match(render(el(LineIcon, {name:'SunMoon'})), /aria-hidden="true"/);
  assert.throws(() => render(el(LineIcon, {name:'Missing'})), /Unknown line icon/);
  const meter = render(el(SegmentedProgress, {label:'Books',value:2,max:3,description:'Two read',
    parts:[{className:'read', amount:2},{className:'extra', amount:0},{className:'todo', amount:1}]}));
  assert.match(meter,/aria-valuenow="2"/);
  assert.match(meter,/aria-valuetext="Two read"/);
  assert.doesNotMatch(meter,/extra/);
});

test('one actionable row, including when a switch or a link is supplied', () => {
  const row = render(el(Row, {title:'Email', checked:true, action:'mail', onClick(){},
    detail:'School and work', value:'Enabled', leading:el(LineIcon,{name:'Info'})}));
  assert.equal(row.match(/<button\b/g)?.length, 1);
  assert.match(row,/role="switch" aria-checked="true"/);
  assert.match(row,/data-action="mail"/);
  assert.match(row,/data-on="true" aria-hidden="true"/);
  assert.doesNotMatch(row,/tabindex=/i);
  assert.match(render(el(Row,{title:'Account', href:'/account'})),/^<a .*href="\/account"/);
  assert.match(render(el(StatusView, {title:'Unavailable', state:'error'})), /role="alert"/);
});

test('a disabled long choice preserves the visible value without submitting or rendering a dialog', () => {
  const html = render(el(Picker, { label:'City', searchLabel:'Find', empty:'No results', closeLabel:'Close', name:'id',
    selected:'p', options:[{key:'p', label:'Prague'}], disabled:true, onSelect(){} }));
  assert.match(html,/aria-haspopup="dialog" aria-expanded="false"/);
  assert.match(html,/Prague/);
  assert.match(html,/<input .*disabled=""/);
  assert.doesNotMatch(html,/<dialog/);
});

test('a compact scope keeps notes in the list and multi-select preserves independent values', () => {
  const items = [{key:'a',label:'Alpha',note:'Current'}, {key:'b',label:'Beta'}, {key:'c',label:'Gamma',disabledReason:'Offline'}];
  const scope = render(el(TextPicker,{ label:'Scope', selected:'b', items, onSelect() {} }));
  const [button, list] = scope.split('</button>', 2);
  assert.match(button, /aria-haspopup="listbox"/);
  assert.match(button, />Beta</);
  assert.doesNotMatch(button, /Current|Alpha/);
  assert.match(list, /Current/);
  assert.match(scope, /Offline/);
  const multi = render(el(ToggleGroup,{ label:'Days', selected:['a','b'], items, onToggle() {} }));
  assert.equal(multi.match(/aria-pressed="true"/g)?.length, 2);
  assert.doesNotMatch(multi, /radiogroup/);
});
