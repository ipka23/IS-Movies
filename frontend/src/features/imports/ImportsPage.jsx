import {useEffect, useRef, useState} from 'react'
import {apiGet, apiSend} from '../../shared/api.js'

const STATUSES = {RUNNING: 'Выполняется', SUCCESS: 'Успешно', FAILED: 'Ошибка'}

function ImportsPage() {
    const fileInput = useRef(null)
    const [fileName, setFileName] = useState('')
    const [rows, setRows] = useState([])
    const [importError, setImportError] = useState('')
    const [historyError, setHistoryError] = useState('')
    const [result, setResult] = useState(null)
    const [uploading, setUploading] = useState(false)
    const [loading, setLoading] = useState(false)

    async function loadHistory() {
        setLoading(true)
        setHistoryError('')
        try {
            setRows(await apiGet('/imports'))
        } catch (err) {
            setHistoryError(err.message)
        } finally {
            setLoading(false)
        }
    }

    useEffect(() => {
        loadHistory()
    }, [])

    async function upload(event) {
        event.preventDefault()
        const form = event.currentTarget
        const file = new FormData(form).get('file')
        setImportError('')
        setResult(null)
        if (!file?.name) {
            setImportError('Выберите файл JSON.')
            return
        }
        setUploading(true)
        try {
            setResult(await apiSend('POST', '/imports', file))
            form.reset()
            setFileName('')
        } catch (err) {
            setImportError(err.message)
        } finally {
            await loadHistory()
            setUploading(false)
        }
    }

    return (
        <section>
            <h2>Импорт фильмов</h2>
            <form className="toolbar" onSubmit={upload}>
                <input ref={fileInput} name="file" type="file" accept=".json,application/json" hidden
                       disabled={uploading} onChange={(event) => {
                    setFileName(event.target.files[0]?.name ?? '')
                    setImportError('')
                }}/>
                <button type="button" onClick={() => fileInput.current.click()} disabled={uploading}
                        aria-describedby="import-file-name">Выбрать файл JSON</button>
                <span id="import-file-name" aria-live="polite">{fileName || 'Файл не выбран'}</span>
                <button disabled={uploading}>{uploading ? 'Загрузка…' : 'Импортировать'}</button>
            </form>
            {importError && <p className="error" role="alert">{importError}</p>}
            {result && <p role="status">Импорт №{result.id} завершён. Добавлено фильмов: {result.added}.</p>}

            <h2>История импорта</h2>
            <div className="toolbar"><button onClick={loadHistory} disabled={loading || uploading}>Обновить</button></div>
            {historyError && <p className="error" role="alert">{historyError}</p>}
            <div className="table-wrapper">
                <table>
                    <thead><tr><th>ID</th><th>Статус</th><th>Пользователь</th><th>Добавлено фильмов</th></tr></thead>
                    <tbody>
                    {rows.map((row) => (
                        <tr key={row.id}>
                            <td>{row.id}</td>
                            <td>{STATUSES[row.status]}</td>
                            <td>{row.user}</td>
                            <td>{row.status === 'SUCCESS' ? row.added : ''}</td>
                        </tr>
                    ))}
                    {rows.length === 0 && <tr><td colSpan={4}>{loading ? 'Загрузка…' : 'Операций пока нет'}</td></tr>}
                    </tbody>
                </table>
            </div>
        </section>
    )
}

export default ImportsPage
