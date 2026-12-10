import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'

vi.mock('../context/AuthContext', () => ({ useAuth: () => ({ user: { id: 1, role: 'RECRUITER' } }) }))
vi.mock('../context/ToastContext', () => ({ useToast: () => ({ success: vi.fn(), error: vi.fn() }) }))
const create = vi.fn()
vi.mock('../api/jobs', () => ({ jobsApi: { create: (...a) => create(...a), update: vi.fn() } }))
vi.mock('../api/users', () => ({ usersApi: { lookup: vi.fn().mockResolvedValue([]) } }))

import JobForm from '../components/jobs/JobForm'

describe('JobForm validation', () => {
  it('blocks submission and shows errors for an empty form', async () => {
    render(<JobForm open onClose={() => {}} />)
    await userEvent.click(screen.getByRole('button', { name: /create job/i }))
    expect(await screen.findByText(/Enter a job title/)).toBeInTheDocument()
    expect(screen.getByText('Enter a department')).toBeInTheDocument()
    expect(screen.getByText(/at least 20 characters/)).toBeInTheDocument()
    expect(create).not.toHaveBeenCalled()
  })

  it('rejects a maximum salary below the minimum', async () => {
    render(<JobForm open onClose={() => {}} />)
    await userEvent.type(screen.getByLabelText('Job title'), 'Backend Engineer')
    await userEvent.type(screen.getByLabelText('Department'), 'Engineering')
    await userEvent.type(screen.getByLabelText('Location'), 'Pune')
    await userEvent.type(screen.getByLabelText('Description'), 'Build and run our hiring platform services.')
    await userEvent.type(screen.getByLabelText('Salary min'), '900000')
    await userEvent.type(screen.getByLabelText('Salary max'), '500000')
    await userEvent.click(screen.getByRole('button', { name: /create job/i }))
    expect(await screen.findByText('Maximum salary must be at least the minimum')).toBeInTheDocument()
    expect(create).not.toHaveBeenCalled()
  })

  it('submits a valid job with skills split into an array', async () => {
    create.mockResolvedValue({ id: 1 })
    render(<JobForm open onClose={() => {}} />)
    await userEvent.type(screen.getByLabelText('Job title'), 'Backend Engineer')
    await userEvent.type(screen.getByLabelText('Department'), 'Engineering')
    await userEvent.type(screen.getByLabelText('Location'), 'Pune')
    await userEvent.type(screen.getByLabelText('Description'), 'Build and run our hiring platform services.')
    await userEvent.type(screen.getByLabelText('Required skills'), 'Java, Spring Boot')
    await userEvent.click(screen.getByRole('button', { name: /create job/i }))
    await waitFor(() => expect(create).toHaveBeenCalled())
    expect(create.mock.calls[0][0]).toMatchObject({ title: 'Backend Engineer', requiredSkills: ['Java', 'Spring Boot'], employmentType: 'FULL_TIME' })
  })
})
