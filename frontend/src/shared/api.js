const API_URL = '/lab1/api'

async function request(path, options) {
    let response
    try {
        response = await fetch(API_URL + path, options)
    } catch (error) {
        throw new Error('Не удалось связаться с сервером. Проверьте соединение и попробуйте ещё раз.', {cause: error})
    }
    await requireOk(response, path)
    return response
}

async function readJson(response) {
    try {
        return await response.json()
    } catch (error) {
        throw new Error('Сервер вернул ответ в неожиданном формате. Попробуйте ещё раз.', {cause: error})
    }
}

async function requireOk(response, path) {
    if (response.ok) {
        return response
    }
    if (response.status === 401 && path !== '/auth/login' && path !== '/auth/register' && path !== '/auth/me') {
        window.dispatchEvent(new Event('session-expired'))
    }
    const error = new Error(await getErrorText(response, path))
    error.status = response.status
    throw error
}

async function getErrorText(response, path) {
    try {
        const data = await response.json()
        if (typeof data.message === 'string' && /\p{Script=Cyrillic}/u.test(data.message)) {
            return data.id === undefined ? data.message : `Импорт №${data.id}: ${data.message}`
        }
        const violations = [
            ...(data.parameterViolations ?? []),
            ...(data.propertyViolations ?? []),
            ...(data.classViolations ?? []),
        ]
        if (violations.length) {
            return violations.map(({path, message}) => {
                const field = path?.split('.').slice(2).join('.')
                const detail = /\p{Script=Cyrillic}/u.test(message ?? '') ? message : 'недопустимое значение'
                return field ? field + ': ' + detail : detail
            }).join('\n')
        }
    } catch (e) {
    }
    if (path.startsWith('/auth/')) {
        if (response.status === 404) {
            return 'Сервер не нашёл API входа и регистрации (HTTP 404).'
        }
        return `Сервер не смог обработать запрос (HTTP ${response.status}).`
    }
    return 'Ошибка ' + response.status
}

export async function apiGet(path) {
    const response = await request(path, {headers: {Accept: 'application/json'}})
    return readJson(response)
}

export async function apiGetPage(path) {
    const response = await request(path, {headers: {Accept: 'application/json'}})
    return {
        items: await readJson(response),
        total: Number(response.headers.get('X-Total-Count')) || 0,
    }
}

export async function apiSend(method, path, body) {
    const options = {method: method, headers: {Accept: 'application/json'}}
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json'
        options.body = body instanceof File ? body : JSON.stringify(body)
    }
    const response = await request(path, options)
    if (response.status === 204) {
        return null
    }
    return readJson(response)
}

export function getSocketUrl() {
    const protocol = window.location.protocol === 'https:' ? 'wss://' : 'ws://'
    return protocol + window.location.host + '/lab1/ws/movies'
}
