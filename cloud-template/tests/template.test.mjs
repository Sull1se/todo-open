import test from 'node:test'
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { start } from './fixture.mjs'
import { Authorization } from '../oauth.mjs'

test('the browser bundle and public notices retain the installed licenses', async (t) => {
  const { origin } = await start(t, { clients: [] })
  const notices = await fetch(origin + '/licenses.txt')
  assert.match(notices.headers.get('content-type'), /^text\/plain/)
  const text = await notices.text()
  assert.match(text, /Timothy Lin/)
  assert.match(text, /Lucide Icons and Contributors/)
  const script = await (await fetch(origin + '/passkeys.js')).text()
  for (const name of ['browser', 'server']) {
    const path = new URL('../node_modules/@simplewebauthn/' + name + '/LICENSE.md', import.meta.url)
    const license = (await readFile(path, 'utf8')).trim().replaceAll('\r\n', '\n')
    assert.ok(text.includes(license), name)
    if (name === 'browser') {
      assert.ok(script.startsWith('/*! @simplewebauthn/browser\n' + license + '\n*/\n'))
      assert.ok(script.includes('SimpleWebAuthnBrowser'))
    }
  }
})

test('the template serves its own login and shared assets without exposing service files', async (t) => {
  const { origin } = await start(t, { clients: [] })
  const page = await fetch(origin)
  assert.equal(page.status, 200)
  const markup = await page.text()
  assert.match(markup, /passkeys\.js/)
  assert.doesNotMatch(markup, /fonts?\//)
  for (const [, path] of markup.matchAll(/(?:src|href)="(\/[^"]+)"/g)) {
    const response = await fetch(origin + path)
    assert.equal(response.status, 200, path)
    assert.ok((await response.text()).length > 0)
  }
  for (const path of [
    '/server.mjs',
    '/package.json',
    '/storage.mjs',
    '/.well-known/assetlinks.json',
  ]) {
    const response = await fetch(origin + path)
    assert.equal(response.status, 404, path)
    await response.text()
  }
})

test('the default template accepts no OAuth clients or unconfigured registrations', async (t) => {
  const { send, cookie } = await start(t, { clients: [] })
  const web = { cookie: cookie() }
  const info = await send('/api/v1/consent-info', { query: 'client_id=example-client' }, web)
  assert.equal(info.status, 400)
  assert.equal(info.value.error, 'invalid_client')
  assert.equal((await send('/oauth/register', {}, web)).status, 404)
  assert.equal((await send('/api/v1/delivery', undefined, web)).value.ntfyEnabled, false)
})

test('a public client must have an exact HTTPS callback and a unique ID', () => {
  const origin = 'https://todo.example'
  const client = { id: 'sample', platform: 'Sample', redirects: ['https://client.example/return'] }
  const oauth = new Authorization({ origin }, [client])
  assert.throws(() => new Authorization({ origin }, [client, client]))
  assert.throws(
    () =>
      new Authorization({ origin }, [{ ...client, redirects: ['http://client.example/return'] }])
  )
  const params = new URLSearchParams({
    client_id: client.id,
    response_type: 'code',
    resource: origin + '/mcp',
    state: 'test',
    code_challenge_method: 'S256',
    code_challenge: 'a'.repeat(43),
    redirect_uri: client.redirects[0],
  })
  assert.equal(oauth.inspect(params.toString()).scope, 'todo.read')
  params.set('redirect_uri', client.redirects[0] + '/other')
  assert.throws(() => oauth.inspect(params.toString()))
})
