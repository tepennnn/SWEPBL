import { useState } from 'react'
import { messageOf, type PaymentMethod } from './api'
import { Modal } from './Modal'

export interface Confirmation {
  title: string
  text: string
  action: string
  dismiss?: string
  danger?: boolean
  /** Lets the user choose how to pay; run gets the code of the chosen method */
  methods?: PaymentMethod[]
  run: (method: string) => Promise<void>
}

export function ConfirmModal({ ask, onClose }: { ask: Confirmation; onClose: () => void }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [method, setMethod] = useState(ask.methods?.[0]?.code ?? '')

  async function run() {
    setBusy(true)
    setError('')
    try {
      await ask.run(method)
      onClose()
    } catch (e) {
      setError(messageOf(e))
      setBusy(false)
    }
  }

  return (
    <Modal title={ask.title} onClose={onClose}>
      <p>{ask.text}</p>
      {ask.methods && (
        <fieldset className="methods">
          <legend>Payment method</legend>
          {ask.methods.map(({ code, label }) => (
            <label key={code}>
              <input type="radio" name="method" checked={method === code} onChange={() => setMethod(code)} />
              {label}
            </label>
          ))}
        </fieldset>
      )}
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
