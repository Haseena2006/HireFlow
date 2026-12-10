import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'

const login = vi.fn()
vi.mock('../context/AuthContext', () => ({ useAuth: () => ({ user: null, login }) }))
vi.mock('../context/ThemeContext', () => ({ useTheme: () => ({ isDark: true, toggle: () => {} }) }))

import Login from '../pages/public/Login'

const setup = () => render(<MemoryRouter><Login /></MemoryRouter>)

describe('Login form', () => {
  it('shows validation errors and does not call the API when empty', async () => {
    setup()
    await userEvent.click(screen.getByRole('button', { name: /^log in$/i }))
    expect(await screen.findByText('Enter your email')).toBeInTheDocument()
    expect(screen.getByText('Enter your password')).toBeInTheDocument()
    expect(login).not.toHaveBeenCalled()
  })

  it('rejects a malformed email', async () => {
    setup()
    await userEvent.type(screen.getByLabelText('Email'), 'not-an-email')
    await userEvent.type(screen.getByLabelText('Password'), 'secret')
    await userEvent.click(screen.getByRole('button', { name: /^log in$/i }))
    expect(await screen.findByText('Enter a valid email address')).toBeInTheDocument()
    expect(login).not.toHaveBeenCalled()
  })

  it('submits valid credentials', async () => {
    login.mockResolvedValue({ role: 'ADMIN' })
    setup()
    await userEvent.type(screen.getByLabelText('Email'), 'a@b.com')
    await userEvent.type(screen.getByLabelText('Password'), 'secret')
    await userEvent.click(screen.getByRole('button', { name: /^log in$/i }))
    await waitFor(() => expect(login).toHaveBeenCalledWith('a@b.com', 'secret'))
  })
})
