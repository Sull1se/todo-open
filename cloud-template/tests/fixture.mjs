import { createServer } from 'node:net'
import assert from 'node:assert/strict'
import { once } from 'node:events'
import { createTodo } from '../server.mjs'
import { secret } from '../identity.mjs'
import { hash } from '../sync.mjs'
const client = 'example-client',
  redirect = 'https://client.example/callback'
export async function start(t, options = {}) {
  const chosen = createServer().listen(0, '127.0.0.1')
  await once(chosen, 'listening')
  const port = chosen.address().port
  await new Promise((resolve) => chosen.close(resolve))
  const origin = 'http://localhost:' + port,
    bootstrap = secret()
  const { factory = createTodo, ...config } = options
  const { auth, store, server, delivery } = factory({
    origin,
    database: ':memory:',
    clients: [{ id: client, platform: 'Sample', redirects: [redirect] }],
    bootstrap,
    ...config,
  })
  server.listen(port, '127.0.0.1')
  await once(server, 'listening')
  t.after(
    () =>
      new Promise((resolve) => {
        server.close(resolve)
        server.closeAllConnections()
      })
  )
  const cookie = () => auth.cookie + '=' + auth.issue('browser', 600000)
  const send = async (path, body, headers = {}) => {
    const form = body instanceof URLSearchParams
    const response = await fetch(origin + path, {
      method: body ? 'POST' : 'GET',
      body: form ? body : JSON.stringify(body),
      headers: {
        'Content-Type': form ? 'application/x-www-form-urlencoded' : 'application/json',
        origin,
        ...headers,
      },
    })
    const text = await response.text()
    return { status: response.status, headers: response.headers, value: text && JSON.parse(text) }
  }
  return { origin, bootstrap, server, store, auth, cookie, send, delivery }
}

// Use the same loopback OAuth flow for standalone HTTP and paired-device tests.
// Only inspect the redirect locally. Never navigate to an external client.
export async function authorizeMcp(fixture, scope = 'todo.read todo.write') {
  const { send, origin, cookie } = fixture
  const web = { cookie: cookie() }
  const challenge = await send('/mcp', { jsonrpc: '2.0', method: 'initialize', id: 1 })
  assert.equal(challenge.status, 401)
  assert.ok(
    challenge.headers.get('www-authenticate').includes('/.well-known/oauth-protected-resource/mcp')
  )
  const { resource, authorization_servers } = (
    await send('/.well-known/oauth-protected-resource/mcp')
  ).value
  const metadata = (await send('/.well-known/oauth-authorization-server')).value
  assert.equal(authorization_servers[0], metadata.issuer)
  assert.deepEqual(metadata.code_challenge_methods_supported, ['S256'])
  assert.equal(resource, origin + '/mcp')
  const verifier = secret()
  const params = {
    client_id: client,
    resource,
    redirect_uri: redirect,
  }
  const query = new URLSearchParams({
    ...params,
    state: secret(),
    response_type: 'code',
    scope,
    code_challenge: hash(verifier),
    code_challenge_method: 'S256',
  }).toString()
  assert.equal(
    (
      await send(
        '/api/v1/consent',
        { query: query + '&redirect_uri=https://invalid.test', allow: true },
        web
      )
    ).status,
    400
  )
  const info = await send('/api/v1/consent-info', { query }, web)
  assert.equal(info.value.platform, 'Sample')
  const response = await send('/api/v1/consent', { query, allow: true }, web)
  const result = new URL(response.value.location)
  assert.equal(result.searchParams.get('iss'), origin)
  const form = new URLSearchParams({
    ...params,
    code: result.searchParams.get('code'),
    grant_type: 'authorization_code',
    code_verifier: verifier,
  })
  const grant = await send('/oauth/token', form)
  assert.equal(grant.status, 200)
  assert.equal((await send('/oauth/token', form)).status, 400)
  const authorize = (token) => ({
    authorization: 'Bearer ' + token,
    accept: 'application/json, text/event-stream',
  })
  const bearer = authorize(grant.value.access_token)
  assert.equal((await send('/api/v1/snapshot', undefined, bearer)).status, 401)
  const rpc = async (method, params) =>
    send('/mcp', { jsonrpc: '2.0', id: 1, method, params }, bearer)
  const call = async (name, args) =>
    (await rpc('tools/call', { name, arguments: args })).value.result
  return {
    ...fixture,
    rpc,
    call,
    web,
    refresh: new URLSearchParams({
      resource,
      client_id: params.client_id,
      grant_type: 'refresh_token',
      refresh_token: grant.value.refresh_token,
    }),
  }
}
