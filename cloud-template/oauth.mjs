import { hash, requireThat } from './sync.mjs'
import { matches } from './identity.mjs'

export const scopes = ['todo.read', 'todo.write']
const lifetime = 3600
const refreshLifetime = 30 * 86400000
function params(values) {
  const result = Object.fromEntries(values)
  requireThat([...values].length === Object.keys(result).length)
  return result
}
export class Authorization {
  constructor(identity, clients = []) {
    requireThat(Array.isArray(clients))
    this.clients = new Map()
    for (const { id, platform, redirects } of clients) {
      requireThat(typeof id === 'string' && id.length && !this.clients.has(id))
      requireThat(typeof platform === 'string' && platform.length)
      requireThat(Array.isArray(redirects) && redirects.length > 0)
      for (const redirect of redirects) {
        requireThat(typeof redirect === 'string' && redirect.trim() === redirect)
        const url = new URL(redirect)
        requireThat(
          url.protocol === 'https:' && !url.username && !url.password && !redirect.includes('#')
        )
      }
      this.clients.set(id, { platform, redirects: [...redirects] })
    }
    this.identity = identity
    this.origin = identity.origin
    this.resource = this.origin + '/mcp'
  }
  metadata() {
    return {
      issuer: this.origin,
      authorization_endpoint: this.origin + '/authorize',
      token_endpoint: this.origin + '/oauth/token',
      authorization_response_iss_parameter_supported: true,
      code_challenge_methods_supported: ['S256'],
      scopes_supported: scopes,
      token_endpoint_auth_methods_supported: ['none'],
      response_types_supported: ['code'],
      grant_types_supported: ['authorization_code', 'refresh_token'],
    }
  }
  protectedResource() {
    return {
      resource: this.resource,
      authorization_servers: [this.origin],
      scopes_supported: scopes,
      bearer_methods_supported: ['header'],
    }
  }
  challenge() {
    return (
      'Bearer resource_metadata="' +
      this.origin +
      '/.well-known/oauth-protected-resource/mcp", scope="todo.read todo.write"'
    )
  }
  identify(id) {
    const client = this.clients.get(id)
    requireThat(client, 400, 'invalid_client')
    return client
  }
  inspect(query) {
    const q = params(new URLSearchParams(query))
    const { platform, redirects } = this.identify(q.client_id)
    requireThat(
      redirects.includes(q.redirect_uri) &&
        q.response_type === 'code' &&
        q.resource === this.resource
    )
    requireThat(
      q.code_challenge_method === 'S256' &&
        /^[A-Za-z0-9_-]{43}$/.test(q.code_challenge) &&
        q.state &&
        q.state.length <= 2048
    )
    const scope = q.scope || 'todo.read'
    requireThat(
      scope.split(' ').every((s) => scopes.includes(s)) && scope.split(' ').includes('todo.read')
    )
    return { platform, scope, callbackOrigin: new URL(q.redirect_uri).origin }
  }
  consent({ query, allow, readOnly }) {
    const { platform, scope } = this.inspect(query)
    const q = params(new URLSearchParams(query))
    const url = new URL(q.redirect_uri)
    url.searchParams.set('iss', this.origin)
    url.searchParams.set('state', q.state)
    if (allow === true) {
      url.searchParams.set(
        'code',
        this.identity.issue('code', 60000, {
          clientId: q.client_id,
          redirect: q.redirect_uri,
          platform,
          challenge: q.code_challenge,
          scope: readOnly === true ? 'todo.read' : scope,
        })
      )
    } else url.searchParams.set('error', 'access_denied')
    return { location: url.href }
  }
  token(form, authorization) {
    const q = params(form)
    const { platform } = this.identify(q.client_id)
    requireThat(q.resource === this.resource, 400, 'invalid_target')
    requireThat(authorization === undefined && q.client_secret === undefined, 400, 'invalid_client')
    const code = q.grant_type === 'authorization_code'
    requireThat(code || q.grant_type === 'refresh_token', 400, 'unsupported_grant_type')
    const grant = code
      ? this.identity.grant('code', q.code)
      : this.identity.grant('refresh', q.refresh_token)
    requireThat(grant.clientId === q.client_id, 400, 'invalid_grant')
    if (code) {
      requireThat(
        this.identify(q.client_id).redirects.includes(grant.redirect),
        400,
        'invalid_grant'
      )
      requireThat(
        q.redirect_uri === grant.redirect &&
          typeof q.code_verifier === 'string' &&
          /^[A-Za-z0-9._~-]{43,128}$/.test(q.code_verifier) &&
          matches(grant.challenge, hash(q.code_verifier)),
        400,
        'invalid_grant'
      )
      this.identity.grant('code', q.code, true)
    } else {
      if (q.scope)
        requireThat(
          q.scope.split(' ').every((s) => grant.scope.split(' ').includes(s)) &&
            q.scope.split(' ').includes('todo.read'),
          400,
          'invalid_scope'
        )
      this.identity.revoke(grant.id)
    }
    const scope = code || !q.scope ? grant.scope : q.scope
    const info = { scope, clientId: q.client_id, platform }
    const refresh_token = this.identity.issue('refresh', refreshLifetime, info)
    const parent = this.identity.grant('refresh', refresh_token).id
    const access_token = this.identity.issue('access', lifetime * 1000, { ...info, parent })
    return { access_token, token_type: 'Bearer', refresh_token, expires_in: lifetime, scope }
  }
}
