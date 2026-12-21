import { useState, type FormEvent } from 'react'
import { messageOf, post, type Role, type User } from './api'
import { KeyTag } from './KeyTag'

/** One rail per room size; null is an empty hook (the key is out) */
const RACK: { capacity: number; label: string; rooms: (string | null)[] }[] = [
  { capacity: 1, label: 'Rooms for 1', rooms: ['1', '2', null, '4', '5'] },
  { capacity: 2, label: 'Rooms for 2', rooms: ['334', null, '336', '337', '338'] },
  { capacity: 4, label: 'Rooms for 4', rooms: ['667', '668', '669', null, '671'] },
]

type Screen = 'choose' | 'customer' | 'staff' | 'register'

const TITLES: Record<Exclude<Screen, 'choose'>, string> = {
  customer: 'Customer login',
  staff: 'Hotel staff login',
  register: 'Create an account',
}

export function WelcomePage({ notice, onLogin }: { notice: string; onLogin: (user: User) => void }) {
  const [screen, setScreen] = useState<Screen>('choose')

  return (
    <div className="welcome">
      <div className="rack" aria-hidden="true">
        {RACK.map((rail) => (
          <div className="rail" key={rail.capacity}>
            <span className="rail-label">{rail.label}</span>
            {rail.rooms.map((room, i) => (
              <span className="hook" key={i}>
                {room && <KeyTag room={room} capacity={rail.capacity} />}
              </span>
            ))}
          </div>
        ))}
      </div>
      <main>
        {screen === 'choose' ? (
          <>
            <h1>Hotel Reservation System</h1>
            <p>Book a room, change your plans, or check out.</p>
            {notice && <p className="error" role="alert">{notice}</p>}
            <div className="doors">
              <button type="button" className="primary" onClick={() => setScreen('customer')}>Customer login</button>
              <button type="button" onClick={() => setScreen('staff')}>Hotel staff login</button>
            </div>
            <p>
              New here?{' '}
              <button type="button" className="link" onClick={() => setScreen('register')}>Create an account</button>
            </p>
          </>
        ) : (
          <AccountForm key={screen} screen={screen} onLogin={onLogin} goTo={setScreen} />
        )}
      </main>
    </div>
  )
}

function AccountForm(props: {
  screen: Exclude<Screen, 'choose'>
  onLogin: (user: User) => void
  goTo: (screen: Screen) => void
}) {
  const registering = props.screen === 'register'
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const values = {
      username: String(form.get('username')),
      password: String(form.get('password')),
    }
    if (registering && values.password !== form.get('repeat')) {
      setError('The two passwords are different. Enter the same one twice.')
      return
    }
    setBusy(true)
    setError('')
    try {
      props.onLogin(
        registering
          ? await post<User>('register', { ...values, name: String(form.get('name')) })
          : await post<User>('login', { ...values, role: props.screen as Role }),
      )
    } catch (e) {
      setError(messageOf(e))
      setBusy(false)
    }
  }

  return (
    <form className="account" onSubmit={submit}>
      <h1>{TITLES[props.screen]}</h1>
      <label>
        Username
        <input name="username" autoComplete="username" autoCapitalize="none" maxLength={50} required autoFocus />
      </label>
      {registering && (
        <label>
          Full name
          <input name="name" autoComplete="name" maxLength={100} required />
        </label>
      )}
      <label>
        Password
        <input
          name="password"
          type="password"
          autoComplete={registering ? 'new-password' : 'current-password'}
          minLength={registering ? 4 : undefined}
          required
        />
      </label>
      {registering && (
        <label>
          Repeat password
          <input name="repeat" type="password" autoComplete="new-password" required />
        </label>
      )}
      {error && <p className="error" role="alert">{error}</p>}
      <div className="form-actions">
        <button className="primary" disabled={busy}>{registering ? 'Create account' : 'Log in'}</button>
        <button type="button" onClick={() => props.goTo('choose')}>Back</button>
      </div>
      {props.screen === 'customer' && (
        <p>
          No account yet?{' '}
          <button type="button" className="link" onClick={() => props.goTo('register')}>Create an account</button>
        </p>
      )}
    </form>
  )
}
