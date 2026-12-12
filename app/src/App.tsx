import { useEffect, useState, type CSSProperties } from 'react'
import { useS, set, uid, ymd, stats, streak, type Routine } from './store'
import { checkUpdate, doUpdate, type Upd } from './update'
import './index.css'

const hue = (s: string) => [...s].reduce((a, c) => a + c.charCodeAt(0) * 37, 11) % 360
const hs = (n: string) => ({ '--h': hue(n) }) as CSSProperties
const when = (r: Routine) => (r.kind === 'at' ? `at ${r.start}` : `${r.start} – ${r.end}`)
const blank = (): Routine => ({ id: uid(), name: '', emoji: '✨', kind: 'range', start: '07:00', end: '08:00', days: [0, 1, 2, 3, 4, 5, 6], tasks: [{ id: uid(), title: '' }] })
const DN = ['S', 'M', 'T', 'W', 'T', 'F', 'S']

function Ring({ p, size = 120 }: { p: number; size?: number }) {
  const r = size / 2 - 9, c = 2 * Math.PI * r
  return <svg width={size} height={size} className="ring"><circle cx={size / 2} cy={size / 2} r={r} /><circle cx={size / 2} cy={size / 2} r={r} className="v" strokeDasharray={c} strokeDashoffset={c * (1 - p)} /><text x="50%" y="52%" textAnchor="middle" dominantBaseline="middle">{Math.round(p * 100)}%</text></svg>
}

function Run({ r, onClose }: { r: Routine; onClose: () => void }) {
  const [i, setI] = useState(0)
  const [res, setRes] = useState<boolean[]>([])
  const n = r.tasks.length, fin = i >= n, done = res.filter(Boolean).length
  useEffect(() => { if (fin) set(s => ({ ...s, logs: [...s.logs.filter(l => !(l.date === ymd() && l.rid === r.id)), { date: ymd(), rid: r.id, done, total: n }] })) }, [fin]) // eslint-disable-line
  const go = (ok: boolean) => { setRes([...res, ok]); setI(i + 1) }
  return <div className="run" style={hs(r.name)}>
    <div className="bars">{r.tasks.map((_, k) => <i key={k} className={k < i ? (res[k] ? 'ok' : 'sk') : k === i ? 'cur' : ''} />)}</div>
    <button className="x" onClick={onClose}>✕</button>
    {fin ? <div className="mid"><Ring p={done / n} size={160} /><h1>{done === n ? 'All done 🎉' : 'Routine complete'}</h1><p className="dim">{done} of {n} tasks · {r.name}</p><button className="go" onClick={onClose}>Close</button></div>
      : <><div className="mid"><p className="dim">{r.emoji} {r.name} · {i + 1}/{n}</p><h1 key={i} className="task">{r.tasks[i].title}</h1></div>
        <div className="acts">{i > 0 && <button className="ghost sm" onClick={() => { setI(i - 1); setRes(res.slice(0, -1)) }}>‹</button>}<button className="ghost" onClick={() => go(false)}>Skip</button><button className="go" onClick={() => go(true)}>{i === n - 1 ? 'Finish' : 'Next'}</button></div></>}
  </div>
}

function Edit({ r0, isNew, onClose }: { r0: Routine; isNew: boolean; onClose: () => void }) {
  const [r, setR] = useState(r0)
  const up = (p: Partial<Routine>) => setR({ ...r, ...p })
  const ok = r.name.trim() && r.tasks.some(t => t.title.trim()) && r.days.length
  const save = () => { const x = { ...r, name: r.name.trim(), tasks: r.tasks.filter(t => t.title.trim()) }; set(s => ({ ...s, routines: isNew ? [...s.routines, x] : s.routines.map(q => q.id === x.id ? x : q) })); onClose() }
  return <div className="sheet"><div className="in" style={hs(r.name)}>
    <div className="row"><input className="emo" value={r.emoji} maxLength={2} onChange={e => up({ emoji: e.target.value })} /><input value={r.name} placeholder="Routine name" onChange={e => up({ name: e.target.value })} /></div>
    <div className="seg">{(['range', 'at'] as const).map(k => <button key={k} className={r.kind === k ? 'on' : ''} onClick={() => up({ kind: k })}>{k === 'range' ? 'From – To' : 'At time'}</button>)}</div>
    <div className="row"><input type="time" value={r.start} onChange={e => up({ start: e.target.value })} />{r.kind === 'range' && <input type="time" value={r.end} onChange={e => up({ end: e.target.value })} />}</div>
    <div className="days">{DN.map((d, k) => <button key={k} className={r.days.includes(k) ? 'on' : ''} onClick={() => up({ days: r.days.includes(k) ? r.days.filter(x => x !== k) : [...r.days, k] })}>{d}</button>)}</div>
    <p className="dim">Tasks</p>
    {r.tasks.map(t => <div className="row" key={t.id}><input value={t.title} placeholder="Task" onChange={e => up({ tasks: r.tasks.map(q => q.id === t.id ? { ...q, title: e.target.value } : q) })} /><button className="ghost sm" onClick={() => up({ tasks: r.tasks.filter(q => q.id !== t.id) })}>✕</button></div>)}
    <button className="ghost" onClick={() => up({ tasks: [...r.tasks, { id: uid(), title: '' }] })}>+ Add task</button>
    <div className="acts"><button className="ghost" onClick={onClose}>Cancel</button>{!isNew && <button className="ghost" onClick={() => { set(s => ({ ...s, routines: s.routines.filter(q => q.id !== r.id) })); onClose() }}>Delete</button>}<button className="go" disabled={!ok} onClick={save}>Save</button></div>
  </div></div>
}

function Stats() {
  const s = useS(), w = stats(s, 7), act = w.filter(x => x.has)
  const avg = act.length ? act.reduce((a, x) => a + x.p, 0) / act.length : 0
  const since = ymd(new Date(Date.now() - 29 * 864e5))
  return <div className="pg"><h2>Analytics</h2>
    <div className="card top"><Ring p={avg} /><div><b>{streak(s)}🔥</b><p className="dim">day streak (≥80%)</p><p className="dim">7-day adherence</p></div></div>
    <div className="card chart">{w.map(x => <div key={x.k}><span style={{ height: `${Math.max(4, x.p * 100)}%`, opacity: x.has ? 1 : 0.2 }} /><small>{DN[x.dow]}</small></div>)}</div>
    <h3>By routine · 30 days</h3>
    {s.routines.map(r => { const L = s.logs.filter(l => l.rid === r.id && l.date >= since), t = L.reduce((a, l) => a + l.total, 0), d = L.reduce((a, l) => a + l.done, 0), p = t ? d / t : 0
      return <div className="card" key={r.id} style={hs(r.name)}><div className="between"><span>{r.emoji} {r.name}</span><b>{Math.round(p * 100)}%</b></div><div className="bar"><i style={{ width: `${p * 100}%` }} /></div><small className="dim">{L.length} runs</small></div> })}
  </div>
}

export default function App() {
  const s = useS()
  const [tab, setTab] = useState<'t' | 's'>('t')
  const [run, setRun] = useState<Routine | null>(null)
  const [ed, setEd] = useState<{ r: Routine; n: boolean } | null>(null)
  const [u, setU] = useState<Upd | null>(null)
  const [pr, setPr] = useState<number | null>(null)
  useEffect(() => { checkUpdate().then(setU).catch(() => { }) }, [])
  const now = new Date().toTimeString().slice(0, 5)
  const list = s.routines.filter(r => r.days.includes(new Date().getDay())).sort((a, b) => a.start.localeCompare(b.start))
  return <div className="app">
    {u && <div className="upd">Update {u.v} available<button onClick={() => doUpdate(u, setPr).catch(() => setPr(null))}>{pr === null ? 'Install' : `${pr}%`}</button></div>}
    {tab === 's' ? <Stats /> : <div className="pg"><p className="dim">{new Date().toLocaleDateString(undefined, { weekday: 'long', month: 'long', day: 'numeric' })}</p><h2>Today</h2>
      {!list.length && <div className="card c"><p>No routines today.</p><p className="dim">Tap + to create your first one.</p></div>}
      {list.map(r => { const l = s.logs.find(x => x.date === ymd() && x.rid === r.id), live = !l && (r.kind === 'range' ? r.start <= now && now < r.end : r.start <= now)
        return <div className={'card rt' + (live ? ' live' : '')} key={r.id} style={hs(r.name)} onClick={() => setRun(r)}>
          <span className="em">{r.emoji}</span><div><b>{r.name}</b><p className="dim">{when(r)} · {r.tasks.length} tasks</p></div>
          <div className="tag">{l ? `✓ ${l.done}/${l.total}` : live ? 'Now' : 'Start'}</div>
          <button className="ghost sm" onClick={e => { e.stopPropagation(); setEd({ r, n: false }) }}>⋯</button></div> })}
    </div>}
    <nav><button className={tab === 't' ? 'on' : ''} onClick={() => setTab('t')}>Today</button><button className="fab" onClick={() => setEd({ r: blank(), n: true })}>+</button><button className={tab === 's' ? 'on' : ''} onClick={() => setTab('s')}>Stats</button></nav>
    {ed && <Edit r0={ed.r} isNew={ed.n} onClose={() => setEd(null)} />}
    {run && <Run r={run} onClose={() => setRun(null)} />}
  </div>
}
