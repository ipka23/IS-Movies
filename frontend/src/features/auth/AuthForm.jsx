import {useState} from 'react'
import {useLocation, useNavigate} from 'react-router-dom'
import {apiSend} from '../../shared/api.js'

export default function AuthForm({registering, onAuthenticated}) {
    const navigate = useNavigate()
    const {state} = useLocation()
    const [error, setError] = useState('')
    const [pending, setPending] = useState(false)

    async function submit(event) {
        event.preventDefault()
        const form = new FormData(event.currentTarget)
        const login = form.get('login')
        const password = form.get('password')
        setError('')
        if (registering && !/^[A-Za-z0-9_.-]{1,100}$/.test(login)) {
            setError('В логине есть недопустимые символы. Используйте латинские буквы, цифры, «.», «-» или «_».')
            return
        }
        if (registering && password !== form.get('confirmation')) {
            setError('Пароли не совпадают')
            return
        }

        setPending(true)
        try {
            const path = registering ? '/auth/register' : '/auth/login'
            onAuthenticated(await apiSend('POST', path, {login, password}))
        } catch (err) {
            setError(err.message)
        } finally {
            setPending(false)
        }
    }

    return (
        <form className="form login-form" onSubmit={submit}>
            <h2>{registering ? 'Регистрация' : 'Вход в систему'}</h2>
            <label>
                Логин
                <input name="login" autoComplete="username" maxLength={100} required/>
            </label>
            <label>
                Пароль
                <input key={registering ? 'new-password' : 'current-password'} name="password" type="password"
                       autoComplete={registering ? 'new-password' : 'current-password'}
                       maxLength={1024} required/>
            </label>
            {registering && (
                <>
                    <label>
                        Повторите пароль
                        <input name="confirmation" type="password" autoComplete="new-password" maxLength={1024} required/>
                    </label>
                </>
            )}
            {error && <p className="error" role="alert">{error}</p>}
            <div className="form-buttons">
                <button type="submit" disabled={pending}>{registering ? 'Создать аккаунт' : 'Войти'}</button>
                <button type="button" onClick={() => navigate(registering ? '/login' : '/register', {state})}
                        disabled={pending}>
                    {registering ? 'Ко входу' : 'Зарегистрироваться'}
                </button>
            </div>
        </form>
    )
}
