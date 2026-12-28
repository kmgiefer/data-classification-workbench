/** One specific problem: a line in an uploaded file, or a field in a request. */
export interface Problem {
  line?: number
  field?: string
  message: string
}

/** Every failed request becomes one of these, with a message that is ready to show. */
export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly problems: Problem[]

  constructor(message: string, status: number, code: string, problems: Problem[] = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.problems = problems
  }
}

const UNREACHABLE = 'The server is not responding. Check that it is running, then try again.'

export async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await send(path, init)
  return (await response.json()) as T
}

/** For endpoints that answer 204 No Content. */
export async function requestWithoutBody(path: string, init?: RequestInit): Promise<void> {
  await send(path, init)
}

export function sendJson<T>(method: 'POST' | 'PUT' | 'PATCH', path: string, body: unknown): Promise<T> {
  return request(path, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
}

async function send(path: string, init?: RequestInit): Promise<Response> {
  let response: Response
  try {
    response = await fetch(path, init)
  } catch (error) {
    if (init?.signal?.aborted) {
      throw error
    }
    throw new ApiError(UNREACHABLE, 0, 'UNREACHABLE')
  }
  if (!response.ok) {
    throw await toApiError(response)
  }
  return response
}

async function toApiError(response: Response): Promise<ApiError> {
  try {
    const body = await response.json()
    if (typeof body.detail === 'string' && typeof body.code === 'string') {
      return new ApiError(body.detail, response.status, body.code, body.errors)
    }
  } catch {
    // Not JSON, so it came from a proxy in front of the API.
  }
  return new ApiError(UNREACHABLE, response.status, 'UNREACHABLE')
}
