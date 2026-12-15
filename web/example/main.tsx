import { useState, useRef } from 'react';
import { createRoot } from 'react-dom/client';
import { Button, Confirm, Field, Heading, Notice, Row, Tabs } from '../index.js';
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
  const [all, setAll] = useState(true);
  const [saved, setSaved] = useState<number[]>([1]);
  const [query, setQuery] = useState('');
  const [picked, setPicked] = useState<number>();
  const [status, setStatus] = useState('3 位联系人 · 1 位常用');
  const result = people.map((p, id) => ({ ...p, id })).filter(person =>
    (all || saved.includes(person.id)) && (person.name + person.detail).includes(query.trim()));
  const person = picked === undefined ? undefined : people[picked];
  const remove = picked !== undefined && saved.includes(picked);
  function change() {
    if (picked === undefined || !person) return;
    setSaved(remove ? saved.filter(v => v !== picked) : [...saved, picked]);
    setStatus(`已将${person.name}${remove ? '移出' : '加入'}常用联系人。`);
    setPicked(undefined);
    if (remove && !all) requestAnimationFrame(() => field.current?.focus());
  }
  return <>
    <Heading title="通讯录" detail="编辑工作室" actions={<Button variant="chip" onClick={() => {
      document.documentElement.dataset.theme = dark ? 'light' : 'dark';
      setDark(!dark);
    }}>{dark ? '浅色' : '深色'}</Button>} />
    <Tabs label="联系人范围" items={[{key: 'all', label: '全部'}, {key: 'saved', label: '常用'}]}
      selected={all ? 'all' : 'saved'} onSelect={k => setAll(k === 'all')} />
    <Field ref={field} type="search" label="查找联系人" placeholder="姓名或分工" value={query}
      onChange={event => setQuery(event.target.value)} />
    <div>
      {result.map(p => <Row key={p.id} title={p.name} detail={p.detail}
        leading={<span aria-hidden="true" className="initial">{p.name[0]}</span>}
        trailing={<span className="favorite">{saved.includes(p.id) ? '移出常用' : '加入常用'}</span>}
        onClick={() => setPicked(p.id)} />)}
      {result.length === 0 && <Notice action={query && <Button variant="text" onClick={() => setQuery('')}>清空搜索</Button>}>
        {query ? '没有匹配的联系人' : '还没有常用联系人'}</Notice>}
    </div>
    <Notice>{status}</Notice>
    {person && <Confirm title={remove ? '移出常用联系人？' : '加入常用联系人？'} accept={remove ? '移出' : '加入'} cancel="取消"
      onAccept={change} onCancel={() => setPicked(undefined)}>
      {person.name} · {person.detail}
    </Confirm>}
  </>;
}

createRoot(document.getElementById('contacts')!).render(<Contacts />);
