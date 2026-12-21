import { useEffect, useState } from 'react'
import { get, messageOf, post, setSessionEndedHandler, type User } from './api'
import { CustomerPage } from './CustomerPage'
import { DeskPage } from './DeskPage'
import { WelcomePage } from './WelcomePage'

export function App() {
  /** undefined until the server has said whether somebody is logged in */
  const [user, setUser] = useState<User | null>()
  const [error, setError] = useState('')

  useEffect(() => {
    setSessionEndedHandler(() => {
      setUser(null)
      setError('You have been logged out. Log in to continue.')
    })
    get<User | null>('session').then(setUser, (e) => {
      setUser(null)
      setError(messageOf(e))
    })
  }, [])

  function loggedIn(next: User) {
    setError('')
    setUser(next)
  }

  async function logOut() {
    try {
      await post('logout')
      setError('')
      setUser(null)
    } catch (e) {
      setError(messageOf(e))
    }
  }

  if (user === undefined) return null
  if (user === null) return <WelcomePage notice={error} onLogin={loggedIn} />

  return (
    <>
      <header className="bar">
        <span className="hotel">Hotel Reservation System</span>
        <span className="who">{user.name || user.username}</span>
        <button type="button" onClick={logOut}>Log out</button>
      </header>
      <main>
        {error && <p className="error" role="alert">{error}</p>}
        {user.role === 'staff' ? <DeskPage /> : <CustomerPage />}
      </main>
    </>
  )
}
