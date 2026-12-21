import { useState } from 'react'
import { messageOf } from './api'
import { Modal } from './Modal'

export interface Confirmation {
  title: string
  text: string
  action: string
  dismiss?: string
  danger?: boolean
  run: () => Promise<void>
}

export function ConfirmModal({ ask, onClose }: { ask: Confirmation; onClose: () => void }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function run() {
    setBusy(true)
    setError('')
    try {
      await ask.run()
      onClose()
    } catch (e) {
      setError(messageOf(e))
      setBusy(false)
    }
  }

  return (
    <Modal title={ask.title} onClose={onClose}>
      <p>{ask.text}</p>
      {error && <p className="error" role="alert">{error}</p>}
      <div className="modal-actions">
        <button type="button" onClick={onClose}>{ask.dismiss ?? 'Go back'}</button>
        <button type="button" className={ask.danger ? 'danger' : 'primary'} disabled={busy} onClick={run}>
          {ask.action}
        </button>
      </div>
    </Modal>
  )
}
