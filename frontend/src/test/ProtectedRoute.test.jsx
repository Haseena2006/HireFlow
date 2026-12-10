import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'

let mockAuth = { user: null, loading: false }
vi.mock('../context/AuthContext', () => ({ useAuth: () => mockAuth }))

import ProtectedRoute from '../components/layout/ProtectedRoute'

const renderAt = (path) => render(
  <MemoryRouter initialEntries={[path]}>
    <Routes>
      <Route path="/login" element={<p>login page</p>} />
      <Route path="/app/dashboard" element={<p>dashboard page</p>} />
      <Route path="/app/users" element={<ProtectedRoute roles={['ADMIN']}><p>users page</p></ProtectedRoute>} />
    </Routes>
  </MemoryRouter>,
)

describe('ProtectedRoute', () => {
  it('redirects anonymous visitors to /login', () => {
    mockAuth = { user: null, loading: false }
    renderAt('/app/users')
    expect(screen.getByText('login page')).toBeInTheDocument()
  })
  it('redirects a user with the wrong role to the dashboard', () => {
    mockAuth = { user: { role: 'RECRUITER' }, loading: false }
    renderAt('/app/users')
    expect(screen.getByText('dashboard page')).toBeInTheDocument()
    expect(screen.queryByText('users page')).not.toBeInTheDocument()
  })
  it('renders the page for an allowed role', () => {
    mockAuth = { user: { role: 'ADMIN' }, loading: false }
    renderAt('/app/users')
    expect(screen.getByText('users page')).toBeInTheDocument()
  })
})
