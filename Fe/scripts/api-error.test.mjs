import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import ts from 'typescript'

const source = readFileSync(new URL('../src/utils/apiError.ts', import.meta.url), 'utf8')
const compiled = ts.transpileModule(source, { compilerOptions: { target: ts.ScriptTarget.ES2022, module: ts.ModuleKind.ESNext } }).outputText
const { describeApiError, apiErrorMessage } = await import(`data:text/javascript;base64,${Buffer.from(compiled).toString('base64')}`)
const failure = (code, message = 'Unexpected Java exception', status = Math.floor(code / 1000)) => ({ response: { status, data: { success: false, error: { code, message } } } })

test('login credentials identify email/password and hide raw exceptions', () => {
  const error = describeApiError(failure(401001))
  assert.deepEqual(Object.keys(error.fields), ['email', 'password'])
  assert.match(error.message, /Email hoặc mật khẩu/)
  assert.doesNotMatch(error.message, /Java|exception/i)
})

test('registration mismatch identifies the four candidate fields without guessing one wrong value', () => {
  const error = describeApiError(failure(400010))
  assert.deepEqual(Object.keys(error.fields), ['studentCode', 'fullName', 'email', 'phone'])
  assert.match(error.message, /đối chiếu/)
})

test('duplicate building and room point to different fields', () => {
  assert.deepEqual(Object.keys(describeApiError(failure(409020)).fields), ['code'])
  assert.deepEqual(Object.keys(describeApiError(failure(409024)).fields), ['roomNumber'])
})

test('validation message from the current Spring response becomes Vietnamese and retains limits', () => {
  const error = describeApiError(failure(400003, 'password: size must be between 8 and 100'))
  assert.equal(error.fields.password, 'Mật khẩu cần từ 8 đến 100 ký tự.')
  assert.doesNotMatch(error.message, /must|size/)
})

test('nested validation paths and field error arrays are accepted', () => {
  const error = describeApiError({ response: { status: 422, data: {
    fieldErrors: [{ field: 'request.fullName', message: 'must not be blank' }, { field: 'email', message: 'must be a well-formed email address' }],
  } } })
  assert.match(error.fields.fullName, /Vui lòng nhập/)
  assert.match(error.fields.email, /định dạng/)
})

test('field error maps and JSON conversion errors identify fields without enum jargon', () => {
  assert.match(describeApiError({ response: { status: 422, data: { errors: { phone: ['must match pattern'] } } } }).fields.phone, /giữ số 0/)
  const error = describeApiError(failure(400002, "Giá trị không hợp lệ cho trường 'requestedRoomType'. Các giá trị hợp lệ: [STANDARD_8]"))
  assert.ok(error.fields.requestedRoomType)
  assert.doesNotMatch(error.message, /STANDARD_8|enum/)
})

test('server failures never mark input fields or reveal technical payloads', () => {
  for (const code of [500001, 500002, 500003, 500004, 500005, 500006, 500007, 500008, 500009]) {
    const error = describeApiError(failure(code, 'SELECT * FROM users; SQLException password=secret'))
    assert.deepEqual(error.fields, {})
    assert.equal(error.kind, 'system')
    assert.doesNotMatch(error.message, /SELECT|SQL|Redis|password=|JSON/)
  }
})

test('connection failures explain recovery and caution against duplicate payment', () => {
  for (const code of ['ERR_NETWORK', 'ECONNABORTED', 'ETIMEDOUT']) {
    const error = describeApiError({ code })
    assert.equal(error.kind, 'connection')
    assert.deepEqual(error.fields, {})
    assert.match(error.message, /lịch sử/)
  }
})

test('permission denied does not blame user input', () => {
  const error = describeApiError(failure(403001))
  assert.equal(error.kind, 'permission')
  assert.deepEqual(error.fields, {})
})

test('money and meter errors point to the relevant amounts', () => {
  assert.ok(describeApiError(failure(409043)).fields.amount)
  assert.ok(describeApiError(failure(400041)).fields.currentValue)
  assert.match(apiErrorMessage(failure(400044)), /lịch sử giao dịch trước khi thanh toán lại/)
})

test('oversized uploads identify the file', () => {
  assert.match(describeApiError({ response: { status: 413 } }).fields.file, /5 MB/)
})

test('unknown HTML/English responses and local errors retain a safe contextual fallback', () => {
  for (const cause of [new Error('Cannot read properties'), { response: { status: 400, data: '<html>nginx exception</html>' } }, null]) {
    assert.equal(apiErrorMessage(cause, 'Chưa tải được danh sách phòng.'), 'Chưa tải được danh sách phòng.')
  }
})
