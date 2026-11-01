// Frontend-only regression check using Chrome DevTools Protocol. All API traffic
// is intercepted; no real accounts, database writes or payments are used.
import assert from 'node:assert/strict'
import { spawn } from 'node:child_process'
import { mkdtemp, mkdir, writeFile } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { once } from 'node:events'
import { existsSync } from 'node:fs'

const origin = process.env.FE_TEST_URL || 'http://127.0.0.1:4178'
const candidates = process.platform === 'win32' ? [
  join(process.env.ProgramFiles || 'C:\\Program Files', 'Google', 'Chrome', 'Application', 'chrome.exe'),
  join(process.env['ProgramFiles(x86)'] || 'C:\\Program Files (x86)', 'Microsoft', 'Edge', 'Application', 'msedge.exe'),
] : ['/usr/bin/google-chrome', '/usr/bin/chromium', '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome']
const executable = process.env.CHROME_PATH || candidates.find(existsSync)
if (!executable) throw new Error('Set CHROME_PATH to an installed Chrome/Chromium executable before running browser checks.')
const profile = await mkdtemp(join(tmpdir(), 'ktx-feedback-browser-'))
const chrome = spawn(executable, ['--headless=new', '--no-first-run', '--no-default-browser-check', '--remote-debugging-port=0', `--user-data-dir=${profile}`, 'about:blank'], { windowsHide: true })
let ws
try {
  const endpoint = await new Promise((resolve, reject) => {
    let output = ''
    const timer = setTimeout(() => reject(new Error('Chrome startup timed out')), 20000)
    chrome.once('error', reject)
    chrome.stderr.on('data', (data) => {
      output += data.toString()
      const match = /DevTools listening on (ws:\/\/[^\s]+)/.exec(output)
      if (match) { clearTimeout(timer); resolve(match[1]) }
    })
  })
  ws = new WebSocket(endpoint)
  await once(ws, 'open')
  let id = 0
  const pending = new Map()
  let sessionId
  let scenario = 'credentials'
  const browserErrors = []
  const apiCalls = []
  const send = (method, params = {}, session = sessionId) => new Promise((resolve, reject) => {
    const requestId = ++id
    const timer = setTimeout(() => { pending.delete(requestId); reject(new Error(`CDP timeout: ${method}`)) }, 20000)
    pending.set(requestId, { resolve, reject, timer })
    ws.send(JSON.stringify({ id: requestId, method, params, ...(session ? { sessionId: session } : {}) }))
  })
  ws.addEventListener('message', (event) => {
    const message = JSON.parse(String(event.data))
    if (message.id) {
      const waiter = pending.get(message.id)
      if (!waiter) return
      clearTimeout(waiter.timer)
      pending.delete(message.id)
      if (message.error) waiter.reject(new Error(message.error.message))
      else waiter.resolve(message.result)
    } else if (message.method === 'Fetch.requestPaused') {
      intercept(message.params).catch((error) => browserErrors.push(error.message))
    } else if (message.method === 'Runtime.exceptionThrown') {
      browserErrors.push(message.params.exceptionDetails.exception?.description || message.params.exceptionDetails.text)
    }
  })

  async function intercept({ requestId, request }) {
    const path = new URL(request.url).pathname.replace(/^\/api\/v1/, '')
    apiCalls.push({ method: request.method, path })
    let status = 200
    let data = []
    let error
    if (scenario === 'slow-credentials' && path === '/auth/login') await new Promise((resolve) => setTimeout(resolve, 500))
    if (request.method === 'OPTIONS') {
      status = 204
    } else if (path === '/auth/login') {
      if (scenario === 'network') return send('Fetch.failRequest', { requestId, errorReason: 'ConnectionRefused' })
      status = scenario === 'server' ? 503 : 401
      error = { code: scenario === 'server' ? 500002 : 401001, message: 'SQL exception: secret=do-not-display' }
    } else if (path === '/auth/register') {
      status = 400
      error = scenario === 'validation'
        ? { code: 400003, message: 'password: size must be between 8 and 100' }
        : { code: 400010, message: 'Thông tin không khớp' }
    } else if (path === '/auth/refresh' && scenario === 'refresh-network') {
      return send('Fetch.failRequest', { requestId, errorReason: 'ConnectionRefused' })
    } else if (path === '/users/me' && scenario === 'refresh-network') {
      status = 401
      error = { code: 401002, message: 'Token expired' }
    } else if (path === '/users/me') {
      data = { id: 'demo-user', username: 'demo', email: 'demo@example.test', role: 'ADMIN', status: 'ACTIVE' }
    } else if (path === '/users/me/profile') {
      data = { userId: 'demo-user', fullName: 'Demo' }
    } else if (path === '/buildings' && request.method === 'POST') {
      status = 409
      error = { code: 409020, message: 'Mã tòa nhà đã tồn tại' }
    } else if (path === '/student-registry' && scenario === 'student-status') {
      data = { content: [{ id: 'student-test', studentCode: 'SVTEST', fullName: 'Sinh vien test', email: 'student@example.test', phone: '0901234567', className: 'CNTT01', status: 'ACTIVE', hasRegisteredAccount: true }], totalElements: 1 }
    } else if (path.startsWith('/student-registry/') && request.method === 'PATCH') {
      status = 503
      error = { code: 500002, message: 'Database connection failed' }
    } else if (path === '/registrations/my' && request.method === 'POST') {
      status = 400
      error = { code: 400035, message: 'Invalid dates' }
    } else if (path === '/requests/types') {
      data = [{ id: 'type-test', code: 'REPAIR', name: 'Sua chua' }]
    } else if (path === '/requests' && request.method === 'POST') {
      data = { id: 'request-test', requestCode: 'YC-TEST', userId: 'demo-user', studentName: 'Demo', title: 'Test', description: 'Test', requestTypeCode: 'REPAIR', requestTypeName: 'Sua chua', priority: 'NORMAL', status: 'PENDING', createdAt: new Date().toISOString(), attachments: [] }
    } else if (path === '/requests/request-test/attachments') {
      status = 400
      error = { code: 400050, message: 'Invalid attachment' }
    } else if (path === '/invoices') {
      data = { content: [{ id: 'invoice-test', invoiceCode: 'HD-TEST', studentName: 'Demo', roomNumber: 'A101', billingPeriod: '2026-10-01', dueDate: '2026-10-31', remainingAmount: 100000, totalAmount: 100000, paidAmount: 0, status: 'ISSUED' }], totalElements: 1 }
    } else if (path === '/payments/direct') {
      status = 409
      error = { code: 409043, message: 'Overpayment' }
    } else if (path === '/contracts') {
      data = { content: [], totalElements: 0 }
    } else if (path === '/buildings' || path === '/rooms' || path === '/student-registry') {
      data = { content: [], totalElements: 0, totalPages: 0 }
    } else if (path.includes('overview')) {
      data = Object.fromEntries(['totalBuildings', 'totalFloors', 'totalRooms', 'availableRooms', 'fullRooms', 'maintenanceRooms', 'totalBeds', 'availableBeds', 'occupiedBeds', 'maintenanceBeds', 'occupancyRate'].map((key) => [key, 0]))
    } else if (request.method !== 'GET') {
      status = 400
      error = { code: 400003, message: 'title: must not be blank' }
    }
    await send('Fetch.fulfillRequest', {
      requestId, responseCode: status,
      responseHeaders: [
        { name: 'Content-Type', value: 'application/json' },
        { name: 'Access-Control-Allow-Origin', value: origin },
        { name: 'Access-Control-Allow-Headers', value: '*' },
        { name: 'Access-Control-Allow-Methods', value: 'GET,POST,PUT,PATCH,DELETE,OPTIONS' },
      ],
      body: Buffer.from(JSON.stringify({ success: !error, data: error ? null : data, error })).toString('base64'),
    })
  }

  const { targetId } = await send('Target.createTarget', { url: 'about:blank' }, null)
  sessionId = (await send('Target.attachToTarget', { targetId, flatten: true }, null)).sessionId
  await send('Page.enable')
  await send('Runtime.enable')
  await send('Emulation.setDeviceMetricsOverride', { width: 1280, height: 900, deviceScaleFactor: 1, mobile: false })
  await send('Fetch.enable', { patterns: [{ urlPattern: '*://*/api/*' }] })
  async function evaluate(expression) {
    const result = await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })
    if (result.exceptionDetails) throw new Error(result.exceptionDetails.exception?.description || result.exceptionDetails.text)
    return result.result.value
  }
  async function waitFor(expression, label) {
    const start = Date.now()
    while (Date.now() - start < 15000) {
      if (await evaluate(expression)) return
      await new Promise((resolve) => setTimeout(resolve, 100))
    }
    const diagnostics = await evaluate('({url:location.href,title:document.title,body:document.body?.innerText.slice(0,1200)})')
    throw new Error(`Timeout waiting for ${label}: ${JSON.stringify({ diagnostics, browserErrors })}`)
  }
  async function navigate(path, selector) {
    await send('Page.navigate', { url: `${origin}${path}` })
    await waitFor(`Boolean(document.querySelector(${JSON.stringify(selector)}))`, selector)
  }
  async function fill(selector, value) {
    await evaluate(`(() => { const input = document.querySelector(${JSON.stringify(selector)}); input.focus(); input.value = ${JSON.stringify(value)}; input.dispatchEvent(new Event('input', { bubbles: true })); })()`)
  }
  async function clickText(text) {
    await evaluate(`(() => { const button = Array.from(document.querySelectorAll('button')).find(b => b.textContent.includes(${JSON.stringify(text)})); if (!button) throw new Error('Button not found'); button.click(); })()`)
  }
  async function submitLogin() {
    await fill('#email', 'demo@example.test')
    await fill('#password', 'test-password-only')
    await clickText('Đăng nhập vào hệ thống')
    await waitFor('Boolean(document.querySelector(".api-error-summary"))', 'error summary')
  }
  async function screenshot(name) {
    await new Promise((resolve) => setTimeout(resolve, 250))
    await mkdir('test-results/error-feedback', { recursive: true })
    const { data } = await send('Page.captureScreenshot', { format: 'png' })
    await writeFile(`test-results/error-feedback/${name}.png`, Buffer.from(data, 'base64'))
  }

  await navigate('/login', '#email')
  await submitLogin()
  assert.equal(await evaluate('location.pathname'), '/login')
  assert.equal(await evaluate('document.querySelectorAll("input[aria-invalid=true]").length'), 2)
  assert.equal(await evaluate('document.activeElement.id'), 'email')
  assert.ok(await evaluate('document.querySelector(".api-error-summary").textContent.includes("Email hoặc mật khẩu")'))
  assert.ok(await evaluate('!document.body.textContent.includes("secret=do-not-display")'))
  await screenshot('login-error')
  await send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 1, mobile: true })
  assert.ok(await evaluate('document.documentElement.scrollWidth <= window.innerWidth + 1'))
  await screenshot('login-error-mobile')
  await send('Emulation.setDeviceMetricsOverride', { width: 1280, height: 900, deviceScaleFactor: 1, mobile: false })
  await fill('#email', 'changed@example.test')
  assert.equal(await evaluate('document.querySelector("#email").getAttribute("aria-invalid")'), 'false')
  assert.equal(await evaluate('document.querySelector("#password").getAttribute("aria-invalid")'), 'true')
  console.log('PASS: login stays visible; related inputs, focus, safe messages and correction state')

  scenario = 'server'
  await submitLogin()
  assert.equal(await evaluate('document.querySelectorAll("input[aria-invalid=true]").length'), 0)
  assert.ok(await evaluate('document.querySelector(".api-error-summary").textContent.includes("Hệ thống đang gặp sự cố")'))
  console.log('PASS: server error does not blame input')

  scenario = 'network'
  await submitLogin()
  assert.ok(await evaluate('document.querySelector(".api-error-summary").textContent.includes("Không kết nối được")'))
  console.log('PASS: network error has recovery guidance')

  scenario = 'slow-credentials'
  await fill('#email', 'first@example.test')
  await clickText('Đăng nhập vào hệ thống')
  await fill('#email', 'updated@example.test')
  await waitFor('Boolean(document.querySelector(".api-error-summary"))', 'delayed login error')
  assert.equal(await evaluate('document.querySelector("#email").getAttribute("aria-invalid")'), 'false')
  assert.equal(await evaluate('document.activeElement.id'), 'email')
  console.log('PASS: delayed response does not mark edited fields or steal focus')

  scenario = 'mismatch'
  await navigate('/register', '#register-student-code')
  for (const [selector, value] of Object.entries({
    '#register-student-code': 'SVTEST', '#register-full-name': 'Nguyen Van Test',
    '#register-email': 'student@example.test', '#register-phone': '0901234567',
    '#register-password': 'test-password-only', '#register-confirm-password': 'test-password-only',
  })) await fill(selector, value)
  await evaluate('document.querySelector("form button[type=submit]").click()')
  await waitFor('document.querySelectorAll("input[aria-invalid=true]").length === 4', 'four mismatched registration fields')
  await screenshot('registration-error')
  scenario = 'validation'
  await evaluate('document.querySelector("form button[type=submit]").click()')
  await waitFor('document.querySelector("#register-password").getAttribute("aria-invalid") === "true"', 'password validation')
  assert.ok(await evaluate('document.querySelector(".api-error-summary").textContent.includes("8 đến 100 ký tự")'))
  console.log('PASS: student mismatch and Spring validation identify exact fields')

  const token = `${Buffer.from('{}').toString('base64url')}.${Buffer.from(JSON.stringify({ sub: 'demo-user', username: 'demo', role: 'ADMIN', exp: Math.floor(Date.now() / 1000) + 3600 })).toString('base64url')}.test`
  await evaluate(`localStorage.setItem('ktx.accessToken', ${JSON.stringify(token)})`)
  await navigate('/facilities', '#app-sidebar-toggle, .app-sidebar')
  await waitFor('Array.from(document.querySelectorAll("button")).some(b=>b.textContent.includes("Thêm tòa nhà"))', 'building button')
  await clickText('Thêm tòa nhà')
  await waitFor('Boolean(document.querySelector("#bld-code"))', 'building modal')
  await fill('#bld-code', 'A')
  await fill('#bld-name', 'Toa A')
  await clickText('Lưu tòa nhà')
  await waitFor('document.querySelector("#bld-code").getAttribute("aria-invalid") === "true"', 'building duplicate error')
  assert.ok(await evaluate('Boolean(document.querySelector("[role=dialog] .api-error-summary"))'))
  await screenshot('building-modal-error')
  await clickText('Hủy')
  await waitFor('!document.querySelector("[role=dialog]")', 'closed modal')
  assert.ok(await evaluate('!document.querySelector(".api-error-summary")'))
  console.log('PASS: duplicate code is marked inside modal and cleared on close')

  await navigate('/billing', '.app-sidebar')
  await waitFor('Array.from(document.querySelectorAll("button")).some(b=>b.textContent.includes("Ghi nhận thanh toán trực tiếp") && !b.disabled)', 'cash payment button')
  await clickText('Ghi nhận thanh toán trực tiếp')
  await waitFor('Boolean(document.querySelector("#payment-amount"))', 'payment modal')
  await fill('#payment-amount', '200000')
  await clickText('Lưu dữ liệu')
  await waitFor('document.querySelector("#payment-amount").getAttribute("aria-invalid") === "true"', 'overpayment amount error')
  assert.ok(await evaluate('document.querySelector("[role=dialog] .api-error-summary").textContent.includes("lớn hơn số tiền còn phải thu")'))
  console.log('PASS: overpayment identifies amount inside billing dialog')

  scenario = 'student-status'
  await navigate('/students', '#student-search')
  await waitFor('Array.from(document.querySelectorAll("button")).some(b=>b.textContent.includes("Tạm ngưng"))', 'student status button')
  await clickText('Tạm ngưng')
  await waitFor('Boolean(document.querySelector(".api-error-summary"))', 'failed status change')
  assert.ok(await evaluate('Array.from(document.querySelectorAll("button")).some(b=>b.textContent.includes("Tạm ngưng"))'))
  assert.ok(await evaluate('!Array.from(document.querySelectorAll("button")).some(b=>b.textContent.includes("Kích hoạt"))'))
  console.log('PASS: failed student update leaves server-backed state unchanged')

  const studentToken = `${Buffer.from('{}').toString('base64url')}.${Buffer.from(JSON.stringify({ sub: 'demo-user', username: 'demo', role: 'USER', exp: Math.floor(Date.now() / 1000) + 3600 })).toString('base64url')}.test`
  await evaluate(`localStorage.setItem('ktx.accessToken', ${JSON.stringify(studentToken)})`)
  await navigate('/portal', '#portal-start')
  await fill('#portal-end', '2026-01-01')
  await clickText('Gửi hồ sơ đăng ký')
  await waitFor('document.querySelector("#portal-end").getAttribute("aria-invalid") === "true"', 'registration dates')
  console.log('PASS: registration date failure marks the relevant dates')

  await navigate('/requests', '#request-title')
  await waitFor('document.querySelector("#request-type").options.length > 0', 'request types')
  await fill('#request-title', 'Can sua den phong')
  await fill('#request-description', 'Den phong khong sang, xin kiem tra.')
  await evaluate(`(() => { const transfer = new DataTransfer(); transfer.items.add(new File(['test'], 'test.pdf', {type:'application/pdf'})); const input = document.querySelector('#request-attachment'); input.files = transfer.files; input.dispatchEvent(new Event('change', {bubbles:true})); })()`)
  await clickText('Gửi yêu cầu')
  await waitFor('document.body.textContent.includes("đã được gửi, nhưng tệp đính kèm chưa tải lên được")', 'partial request success')
  assert.equal(apiCalls.filter((call) => call.path === '/requests' && call.method === 'POST').length, 1)
  await clickText('Gửi lại tệp đính kèm')
  await waitFor('!document.querySelector("button[aria-busy=true]")', 'attachment retry')
  assert.equal(apiCalls.filter((call) => call.path === '/requests' && call.method === 'POST').length, 1)
  assert.equal(apiCalls.filter((call) => call.path === '/requests/request-test/attachments' && call.method === 'POST').length, 2)
  assert.equal(await evaluate('document.querySelector("#request-attachment").getAttribute("aria-invalid")'), 'true')
  console.log('PASS: failed attachment retries reuse the existing request without duplication')

  scenario = 'refresh-network'
  await evaluate(`localStorage.setItem('ktx.accessToken', ${JSON.stringify(token)}); localStorage.setItem('ktx.refreshToken', 'test-refresh-token')`)
  await navigate('/facilities', '.app-sidebar')
  await waitFor('Boolean(document.querySelector(".api-error-summary"))', 'refresh connection error')
  assert.equal(await evaluate('location.pathname'), '/facilities')
  assert.ok(await evaluate('Boolean(localStorage.getItem("ktx.accessToken"))'))
  assert.ok(await evaluate('document.querySelector(".api-error-summary").textContent.includes("Không kết nối được")'))
  console.log('PASS: temporary refresh network failure keeps the session and current screen')

  assert.deepEqual(browserErrors, [])
  console.log(`Frontend browser checks passed; ${apiCalls.length} API requests were intercepted. No backend writes.`)
} finally {
  ws?.close()
  chrome.kill()
}
