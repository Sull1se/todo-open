import { randomBytes, randomUUID, timingSafeEqual } from 'node:crypto'
import {
  generateRegistrationOptions,
  verifyRegistrationResponse,
  generateAuthenticationOptions,
  verifyAuthenticationResponse,
} from '@simplewebauthn/server'
import { hash, requireThat, Problem } from './sync.mjs'

export const secret = () => randomBytes(32).toString('base64url')
export const matches = (a, b) =>
  typeof a === 'string' &&
  typeof b === 'string' &&
  timingSafeEqual(Buffer.from(hash(a)), Buffer.from(hash(b)))
const day = 86400000
export class Identity {
  constructor(sql, origin, bootstrap) {
    this.sql = sql
    this.origin = origin
    this.rpID = new URL(origin).hostname
    this.bootstrap = bootstrap
    this.cookie = origin.startsWith('https:') ? '__Host-todo' : 'todo-local'
    this.attempts = new Map()
    sql.exec(`
      CREATE TABLE IF NOT EXISTS owner(id INTEGER PRIMARY KEY CHECK(id=1), credential TEXT NOT NULL, publicKey BLOB NOT NULL, counter INTEGER NOT NULL);
      CREATE TABLE IF NOT EXISTS grants(id TEXT PRIMARY KEY, kind TEXT NOT NULL, digest TEXT NOT NULL UNIQUE, expires INTEGER NOT NULL, info TEXT NOT NULL);
    `)
  }
  registered() {
    return !!this.sql.prepare('SELECT id FROM owner').get()
  }
  limit(key, max = 15) {
    const now = Date.now()
    let state = this.attempts.get(key)
    if (!state || state.until <= now) {
      state = { count: 0, until: now + 60000 }
      this.attempts.set(key, state)
    }
    requireThat(++state.count <= max, 429, 'slow_down')
  }
  issue(kind, lifetime, info = {}, value = secret()) {
    const now = Date.now()
    this.sql.prepare('DELETE FROM grants WHERE expires<=?').run(now)
    this.sql
      .prepare('INSERT INTO grants VALUES(?,?,?,?,?)')
      .run(randomUUID(), kind, hash(value), now + lifetime, JSON.stringify(info))
    return value
  }
  grant(kind, value, consume = false) {
    requireThat(
      typeof value === 'string' && value.length > 0 && value.length < 1024,
      401,
      'unauthorized'
    )
    const query = consume
      ? 'DELETE FROM grants WHERE kind=? AND digest=? AND expires>? RETURNING *'
      : 'SELECT * FROM grants WHERE kind=? AND digest=? AND expires>?'
    const row = this.sql.prepare(query).get(kind, hash(value), Date.now())
    requireThat(row, 401, 'unauthorized')
    return { kind, id: row.id, ...JSON.parse(row.info) }
  }
  browser(req) {
    const token = req.headers.cookie
      ?.split(/;\s*/)
      .find((v) => v.startsWith(this.cookie + '='))
      ?.slice(this.cookie.length + 1)
    return this.grant('browser', token)
  }
  actor(req) {
    const header = req.headers.authorization
    if (header) {
      requireThat(header.startsWith('Bearer '), 401, 'unauthorized')
      return this.grant('device', header.slice(7))
    }
    return this.browser(req)
  }
  setSession(res, token) {
    const secure = this.origin.startsWith('https:') ? '; Secure' : ''
    res.setHeader(
      'Set-Cookie',
      this.cookie +
        '=' +
        token +
        '; HttpOnly; SameSite=Lax; Path=/; Max-Age=' +
        (token ? 30 * 86400 : 0) +
        secure
    )
  }
  async options({ setup }) {
    this.limit('options', 30)
    const register = !this.registered()
    if (register)
      requireThat(
        this.bootstrap?.length >= 32 && matches(this.bootstrap, setup),
        403,
        'setup_required'
      )
    const options = register
      ? await generateRegistrationOptions({
          rpID: this.rpID,
          rpName: 'Todo',
          userName: 'Todo',
          authenticatorSelection: { residentKey: 'required', userVerification: 'required' },
        })
      : await generateAuthenticationOptions({ rpID: this.rpID, userVerification: 'required' })
    const ticket = this.issue('challenge', 120000, { register, challenge: options.challenge })
    return { ticket, register, options }
  }
  async verify({ ticket, response }, res) {
    const { register, challenge } = this.grant('challenge', ticket, true)
    const common = {
      response,
      expectedChallenge: challenge,
      expectedOrigin: this.origin,
      expectedRPID: this.rpID,
      requireUserVerification: true,
    }
    const owner = this.sql.prepare('SELECT * FROM owner').get()
    try {
      if (register) {
        requireThat(!owner, 403)
        const result = await verifyRegistrationResponse(common)
        requireThat(result.verified, 403)
        const { id, publicKey, counter } = result.registrationInfo.credential
        requireThat(
          this.sql
            .prepare('INSERT OR IGNORE INTO owner VALUES(1,?,?,?)')
            .run(id, publicKey, counter).changes === 1,
          403
        )
        this.bootstrap = undefined
      } else {
        requireThat(owner && response.id === owner.credential, 403)
        const result = await verifyAuthenticationResponse({
          ...common,
          credential: { id: owner.credential, publicKey: owner.publicKey, counter: owner.counter },
        })
        requireThat(result.verified, 403)
        requireThat(
          this.sql
            .prepare('UPDATE owner SET counter=? WHERE id=1 AND counter=?')
            .run(result.authenticationInfo.newCounter, owner.counter).changes === 1,
          403
        )
      }
    } catch {
      throw new Problem(403, 'passkey_failed')
    }
    this.setSession(res, this.issue('browser', 30 * day))
    return { ok: true }
  }
  pairCode() {
    this.sql.prepare("DELETE FROM grants WHERE kind='pair'").run()
    const code = randomBytes(8).toString('hex').toUpperCase()
    this.issue('pair', 300000, {}, code)
    return { code, expiresIn: 300 }
  }
  pair({ code }) {
    this.limit('pair', 10)
    requireThat(typeof code === 'string')
    this.grant('pair', code.replace(/[ -]/g, '').toUpperCase(), true)
    return { token: this.issue('device', 365 * day, { created: Date.now() }) }
  }
  devices() {
    return this.sql
      .prepare(
        "SELECT id,kind,expires,coalesce(json_extract(info,'$.platform'),'MCP client') AS platform,json_extract(info,'$.scope') AS scope FROM grants WHERE kind IN ('device','refresh') AND expires>? ORDER BY expires"
      )
      .all(Date.now())
      .map((d) => (d.kind === 'device' ? { id: d.id, kind: d.kind, expires: d.expires } : d))
  }
  revoke(id) {
    requireThat(typeof id === 'string')
    this.sql
      .prepare("DELETE FROM grants WHERE id=? AND kind IN ('device','browser','refresh')")
      .run(id)
    this.sql
      .prepare("DELETE FROM grants WHERE kind='access' AND json_extract(info,'$.parent')=?")
      .run(id)
    return { ok: true }
  }
}
