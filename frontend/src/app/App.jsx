import {useEffect, useState} from 'react'
import {Link, Navigate, NavLink, Outlet, Route, Routes, useLocation, useNavigate} from 'react-router-dom'
import {apiGet, apiSend} from '../shared/api.js'
import AuthForm from '../features/auth/AuthForm.jsx'
import ImportsPage from '../features/imports/ImportsPage.jsx'
import MoviesPage from '../features/movies/MoviesPage.jsx'
import PersonsPage from '../features/persons/PersonsPage.jsx'
import SpecialPage from '../features/special/SpecialPage.jsx'

const TABS = [
    ['/movies', 'Фильмы'],
    ['/persons', 'Люди'],
    ['/special', 'Специальные операции'],
    ['/imports', 'Импорт'],
]

function showValidationError({target}) {
    const {validity} = target
    if (validity.valueMissing) {
        target.setCustomValidity(target.type === 'file' ? 'Выберите файл.' : 'Заполните это поле.')
    } else if (validity.badInput) {
        target.setCustomValidity('Введите число.')
    } else if (validity.stepMismatch) {
        target.setCustomValidity('Введите целое число.')
    } else if (!validity.customError) {
        target.setCustomValidity('Проверьте значение этого поля.')
    }
}

function CatalogLayout({user, onLogout}) {
    return (
        <>
            <div className="toolbar">
                <span>{user.login} · {user.role === 'ADMIN' ? 'Администратор' : 'Пользователь'}</span>
                <button onClick={onLogout}>Выйти</button>
            </div>
            <nav className="tabs" aria-label="Разделы приложения">
                {TABS.map(([path, label]) => <NavLink key={path} to={path}>{label}</NavLink>)}
            </nav>
            <Outlet/>
        </>
    )
}

function App() {
    const location = useLocation()
    const navigate = useNavigate()
    const [user, setUser] = useState(null)
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')

    useEffect(() => {
        let active = true
        function expire() {
            setUser(null)
        }
        window.addEventListener('session-expired', expire)
        apiGet('/auth/me')
            .then((identity) => { if (active) setUser(identity) })
            .catch((err) => { if (active && err.status !== 401) setError(err.message) })
            .finally(() => { if (active) setLoading(false) })
        return () => {
            active = false
            window.removeEventListener('session-expired', expire)
        }
    }, [])

    async function logout() {
        try {
            await apiSend('POST', '/auth/logout')
            setUser(null)
            navigate('/login', {replace: true})
            setError('')
        } catch (err) {
            if (err.status !== 401) setError(err.message)
        }
    }

    function authenticate(identity) {
        setUser(identity)
        setError('')
    }

    const afterLogin = location.state?.from ?? '/movies'

    return (
        <main className="app" onInvalidCapture={showValidationError}
              onChangeCapture={({target}) => target.setCustomValidity?.('')}>
            <h1>Фильмы</h1>
            {error && <p className="error" role="alert">{error}</p>}
            {loading ? <p>Загрузка…</p> : (
                <Routes>
                    <Route path="/login" element={user ? <Navigate to={afterLogin} replace/> :
                        <AuthForm key="login" registering={false} onAuthenticated={authenticate}/>}/>
                    <Route path="/register" element={user ? <Navigate to={afterLogin} replace/> :
                        <AuthForm key="register" registering onAuthenticated={authenticate}/>}/>
                    <Route element={user ? <CatalogLayout user={user} onLogout={logout}/> :
                        <Navigate to="/login" replace state={{from: location}}/>}>
                        <Route index element={<Navigate to="/movies" replace/>}/>
                        <Route path="/movies" element={<MoviesPage/>}/>
                        <Route path="/persons" element={<PersonsPage/>}/>
                        <Route path="/special" element={<SpecialPage/>}/>
                        <Route path="/imports" element={<ImportsPage/>}/>
                        <Route path="*" element={<p>Страница не найдена. <Link to="/movies">К фильмам</Link></p>}/>
                    </Route>
                </Routes>
            )}
        </main>
    )
}

export default App
