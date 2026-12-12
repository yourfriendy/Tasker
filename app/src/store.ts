import { useSyncExternalStore } from 'react'
export type Task = { id: string; title: string }
export type Routine = { id: string; name: string; emoji: string; kind: 'range' | 'at'; start: string; end: string; days: number[]; tasks: Task[] }
export type Log = { date: string; rid: string; done: number; total: number }
type S = { routines: Routine[]; logs: Log[] }
const K = 'rhythm.v1'
let s: S = { routines: [], logs: [] }
try { s = JSON.parse(localStorage.getItem(K) || '') } catch { /* first run */ }
const subs = new Set<() => void>()
export const set = (f: (x: S) => S) => { s = f(s); try { localStorage.setItem(K, JSON.stringify(s)) } catch { /* full */ } subs.forEach(x => x()) }
export const useS = () => useSyncExternalStore(f => { subs.add(f); return () => { subs.delete(f) } }, () => s)
export const uid = () => Math.random().toString(36).slice(2, 9)
export const ymd = (d = new Date()) => d.toLocaleDateString('sv')
export function stats(x: S, n: number) {
  const out = []
  for (let i = n - 1; i >= 0; i--) {
    const d = new Date(); d.setDate(d.getDate() - i)
    const k = ymd(d); let tot = 0, dn = 0
    for (const r of x.routines) if (r.days.includes(d.getDay())) { tot += r.tasks.length; dn += x.logs.find(l => l.date === k && l.rid === r.id)?.done ?? 0 }
    out.push({ k, dow: d.getDay(), p: tot ? dn / tot : 0, has: tot > 0 })
  }
  return out
}
export function streak(x: S) {
  const d = stats(x, 60).filter(v => v.has).reverse(); let n = 0
  for (let i = 0; i < d.length; i++) { if (d[i].p >= 0.8) n++; else if (i > 0) break }
  return n
}
