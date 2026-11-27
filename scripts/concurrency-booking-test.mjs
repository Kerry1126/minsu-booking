/**
 * Repeatable high-concurrency booking check.
 * Start the Spring Boot service first, then run:
 * node scripts/concurrency-booking-test.mjs
 *
 * Optional: BASE_URL, CONCURRENCY, TEST_HOMESTAY_ID, TEST_ROOM_TYPE_ID.
 * Successful test orders are cancelled automatically at the end.
 */
const baseUrl = process.env.BASE_URL || 'http://localhost:8080'
const concurrency = Number(process.env.CONCURRENCY || 30)
const date = new Date()
date.setDate(date.getDate() + 45)
const checkInDate = date.toISOString().slice(0, 10)
date.setDate(date.getDate() + 2)
const checkOutDate = date.toISOString().slice(0, 10)
const username = `loadtest_${Date.now()}`
const password = 'LoadTest123!'

const request = async (path, options = {}) => {
  const response = await fetch(`${baseUrl}${path}`, options)
  const text = await response.text()
  let data = text
  try { data = JSON.parse(text) } catch (_) {}
  return { ok: response.ok, status: response.status, data }
}

const register = await request('/api/user/register', {
  method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ username, password })
})
if (!register.ok) throw new Error(`测试用户注册失败：${register.data}`)

const login = await request('/api/user/login', {
  method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ username, password })
})
if (!login.ok || !login.data.token) throw new Error(`测试用户登录失败：${login.data}`)
const headers = { 'Content-Type': 'application/json', Authorization: `Bearer ${login.data.token}` }

const homestays = await request('/api/homestay/list', { headers })
const homestayId = Number(process.env.TEST_HOMESTAY_ID || homestays.data?.[0]?.id)
if (!homestayId) throw new Error('没有可用于压测的民宿')
const roomTypes = await request(`/api/room-type/list?homestayId=${homestayId}`, { headers })
const roomTypeId = Number(process.env.TEST_ROOM_TYPE_ID || roomTypes.data?.[0]?.id)
if (!roomTypeId) throw new Error('没有可用于压测的房型')

const startedAt = performance.now()
const results = await Promise.all(Array.from({ length: concurrency }, () => request('/api/order/add', {
  method: 'POST', headers,
  body: JSON.stringify({
    homestayId, roomTypeId, checkInDate, checkOutDate,
    guestCount: 1, contactName: '并发测试用户', contactPhone: '13900000000', remark: '自动压测订单'
  })
})))
const elapsedMs = Math.round(performance.now() - startedAt)
const successes = results.filter(item => item.ok)
const failures = results.filter(item => !item.ok)
const serverErrorCount = failures.filter(item => item.status >= 500).length

await Promise.all(successes.map(order => request(`/api/order/${order.data.id}/cancel`, {
  method: 'PUT', headers
})))

const report = {
  concurrency,
  checkInDate,
  checkOutDate,
  successCount: successes.length,
  rejectedCount: failures.length,
  serverErrorCount,
  elapsedMs,
  requestsPerSecond: Number((concurrency / (elapsedMs / 1000)).toFixed(2)),
  noOversell: successes.length <= 3 && serverErrorCount === 0,
  rejectionSamples: failures.slice(0, 3).map(item => item.data)
}
console.log(JSON.stringify(report, null, 2))
if (!report.noOversell) process.exitCode = 1
