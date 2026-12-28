/* 从化香米 · 离线缓存
 * 策略：应用外壳预缓存；页面导航 network-first（断网回退到已缓存的首页壳）；
 * 静态资源（图片、JS、CSS、字体样式表）stale-while-revalidate；
 * /api/ 与跨域请求一律不接管，避免脏数据与第三方资源失效。
 */
const VERSION = 'v2'
const SHELL_CACHE = `conghua-shell-${VERSION}`
const RUNTIME_CACHE = `conghua-runtime-${VERSION}`
const SHELL = ['/', '/favicon.svg', '/images/banner-dawn.jpg', '/images/aerial-river.jpg']

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(SHELL_CACHE).then((cache) => cache.addAll(SHELL)).then(() => self.skipWaiting())
  )
})

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    const keys = await caches.keys()
    await Promise.all(
      keys.filter((k) => k !== SHELL_CACHE && k !== RUNTIME_CACHE).map((k) => caches.delete(k))
    )
    await self.clients.claim()
  })())
})

async function networkFirst(request) {
  try {
    const fresh = await fetch(request)
    // 只有根路径导航才写入首页壳缓存：把 /article/12 的响应写进 '/' 会让离线首页变成别的文档
    if (new URL(request.url).pathname === '/') {
      const cache = await caches.open(SHELL_CACHE)
      cache.put('/', fresh.clone())
    }
    return fresh
  } catch (err) {
    const cached = await caches.match('/')
    if (cached) return cached
    return new Response('当前处于离线状态，此页面尚未缓存。', {
      status: 503,
      headers: { 'Content-Type': 'text/plain; charset=utf-8' }
    })
  }
}

async function staleWhileRevalidate(request) {
  const cache = await caches.open(RUNTIME_CACHE)
  const cached = await cache.match(request)
  const network = fetch(request)
    .then((res) => {
      if (res && res.ok) cache.put(request, res.clone())
      return res
    })
    .catch(() => null)
  if (cached) return cached
  const res = await network
  return res || new Response('', { status: 504 })
}

self.addEventListener('fetch', (event) => {
  const request = event.request
  if (request.method !== 'GET') return

  const url = new URL(request.url)
  // 跨域（web 字体、高德地图）不接管，避免第三方资源被错误缓存
  if (url.origin !== self.location.origin) return
  // 接口与用户上传都不缓存：前者是实时数据，后者会随重新上传变化
  if (url.pathname.startsWith('/api/') || url.pathname.startsWith('/uploads/')) return

  if (request.mode === 'navigate') {
    event.respondWith(networkFirst(request))
    return
  }
  event.respondWith(staleWhileRevalidate(request))
})
