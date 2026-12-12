import { App } from '@capacitor/app'
import { Capacitor, registerPlugin } from '@capacitor/core'
const REPO = 'yourfriendy/Tasker'
type Apk = { download(o: { url: string }): Promise<void>; install(): Promise<{ needsPermission?: boolean }>; addListener(e: 'progress', f: (p: { percent: number }) => void): Promise<{ remove(): void }> }
const Apk = registerPlugin<Apk>('ApkInstaller')
export type Upd = { v: string; url: string }
const newer = (a: string, b: string) => { const x = a.replace(/^v/, '').split('.').map(Number), y = b.split('.').map(Number); for (let i = 0; i < 3; i++) { if ((x[i] || 0) !== (y[i] || 0)) return (x[i] || 0) > (y[i] || 0) } return false }
export async function checkUpdate(): Promise<Upd | null> {
  if (!Capacitor.isNativePlatform()) return null
  const cur = (await App.getInfo()).version
  const r = await (await fetch(`https://api.github.com/repos/${REPO}/releases/latest`)).json()
  const a = (r.assets || []).find((x: { name: string }) => x.name.endsWith('.apk'))
  return a && newer(r.tag_name, cur) ? { v: r.tag_name, url: a.browser_download_url } : null
}
export async function doUpdate(u: Upd, on: (p: number) => void) {
  const h = await Apk.addListener('progress', e => on(e.percent))
  try { await Apk.download({ url: u.url }); await Apk.install() } finally { h.remove() }
}
