import { useState, useRef } from 'react';
import { createRoot } from 'react-dom/client';
import { Button, Choice, TextPicker, Confirm, installSurfaceNavigation, presentDialog, Input, InputGroup, LineIcon, Page, PageHeader, Notice, Row, RowGroup, Picker, Sheet, Tabs } from '../index.js';
import '../../dist/web/style.css';
import './contacts.css';

const people = [
  { name: '林溪', detail: '插画与绘本' },
  { name: '陈舟', detail: '摄影' },
  { name: '程遥', detail: '编辑' },
];

function Contacts() {
  const [dark, setDark] = useState(matchMedia('(prefers-color-scheme: dark)').matches);
  const field = useRef<HTMLInputElement>(null);
  const help = useRef<HTMLDialogElement>(null);
  const [group, setGroup] = useState<"everyone" | "team">("everyone");
  const [all, setAll] = useState(true);
  const [saved, setSaved] = useState<number[]>([1]);
  const [query, setQuery] = useState('');
  const [picked, setPicked] = useState<number>();
  const [top, setTop] = useState('');
  const [details, setDetails] = useState(true);
  const [byName, setByName] = useState(false);
  const [menu, setMenu] = useState<'display' | 'order'>();
  const [status, setStatus] = useState('');
  const result = people.map((p, id) => ({ ...p, id })).filter(person =>
    (group === "everyone" || person.id < 2) && (all || saved.includes(person.id)) && (person.name + person.detail).includes(query.trim()));
  if (byName) result.sort((a, b) => a.name.localeCompare(b.name, 'zh-CN'));
  if (top) result.sort((a, b) => Number(b.id === +top) - Number(a.id === +top));
  const person = picked === undefined ? undefined : people[picked];
  const remove = picked !== undefined && saved.includes(picked);
  function change() {
    if (picked === undefined || !person) return;
    setSaved(remove ? saved.filter(v => v !== picked) : [...saved, picked]);
    setStatus(`已将${person.name}${remove ? '移出' : '加入'}常用联系人。`);
    setPicked(undefined);
    if (remove && !all) requestAnimationFrame(() => field.current?.focus());
  }
  return <Page width="reading">
    <PageHeader title="通讯录" detail="编辑工作室"
      scope={<TextPicker label="联系人分组" items={[{key: 'everyone', label: '所有人'}, {key: 'team', label: '协作组'}]}
        selected={group} onSelect={setGroup} />}
      actions={<Button variant="chip" onClick={() => {
        document.documentElement.dataset.theme = dark ? 'light' : 'dark';
        setDark(!dark);
      }}><LineIcon name="SunMoon" />{dark ? '浅色' : '深色'}</Button>}
      navigation={<Tabs label="联系人范围" items={[{key: 'all', label: '全部'}, {key: 'saved', label: '常用'}]}
        selected={all ? 'all' : 'saved'} onSelect={k => setAll(k === 'all')} />}
      toolbar={<Button variant="text" aria-haspopup="dialog" onClick={() => setMenu('display')}>显示选项</Button>} />
    <div className="linen-field">
      <label htmlFor="contacts-search">查找联系人</label>
      <InputGroup>
        <LineIcon name="Search" />
        <Input id="contacts-search" ref={field} type="search" placeholder="姓名或分工" value={query}
          onChange={event => setQuery(event.target.value)} />
        {query && <Button variant="quiet" onClick={() => { setQuery(''); field.current?.focus(); }}>清空搜索</Button>}
      </InputGroup>
    </div>
    <div>
      {result.map(p => <Row key={p.id} title={p.name} detail={details && p.detail}
        leading={<span aria-hidden="true" className="initial">{p.name[0]}</span>}
        trailing={<span className="favorite">{saved.includes(p.id) ? '移出常用' : '加入常用'}</span>}
        onClick={() => setPicked(p.id)} />)}
      {result.length === 0 && <Notice>
        {query ? '没有匹配的联系人' : '还没有常用联系人'}</Notice>}
    </div>
    <Notice>{status || `${result.length} 位联系人 · ${result.filter(p => saved.includes(p.id)).length} 位常用`}</Notice>
    <Button variant="text" aria-haspopup="dialog" onClick={() => presentDialog(help.current!)}>键盘操作</Button>
    <dialog className="linen-panel" ref={help} aria-labelledby="help-title">
      <h2 id="help-title">键盘操作</h2>
      <p>按 Tab 移动焦点。打开分组后用方向键浏览，按 Enter 选定，按 Esc 返回。</p>
      <form method="dialog" className="linen-actions"><Button type="submit" value="ok">知道了</Button></form>
    </dialog>
    {menu && <Sheet title={menu === 'display' ? '显示选项' : '排序方式'} menu={menu} closeLabel="关闭" backLabel="返回"
      onClose={() => setMenu(undefined)} onBack={menu === 'order' ? () => setMenu('display') : undefined}>
      {menu === 'display'
        ? <RowGroup>
          <Row action="order" title="排序方式" value={byName ? '姓名' : '默认'} leading={<LineIcon name="ArrowUp" />}
            onClick={() => setMenu('order')} />
          <Row title="显示备注" detail="在姓名下方显示联系人备注" checked={details} leading={<LineIcon name="Info" />}
            onClick={() => setDetails(!details)} />
          <Picker label="置顶联系人" searchLabel="搜索姓名" closeLabel="关闭" empty="没有匹配的联系人"
            selected={top} onSelect={setTop} options={[
              {key: '', label: '不置顶'},
              ...people.map((p, i) => ({ key: String(i), label: p.name, detail: p.detail,
                disabledReason: group === 'team' && i > 1 ? '不在协作组' : undefined })),
            ]} />
        </RowGroup>
        : <Choice label="排序方式" items={[{key: 'default', label: '默认'}, {key: 'name', label: '姓名'}]}
          selected={byName ? 'name' : 'default'} onSelect={value => setByName(value === 'name')} />}
    </Sheet>}
    {person && <Confirm title={remove ? '移出常用联系人？' : '加入常用联系人？'} accept={remove ? '移出' : '加入'} cancel="取消"
      onAccept={change} onCancel={() => setPicked(undefined)}>
      {person.name} · {person.detail}
    </Confirm>}
  </Page>;
}

installSurfaceNavigation();
createRoot(document.getElementById('contacts')!).render(<Contacts />);
