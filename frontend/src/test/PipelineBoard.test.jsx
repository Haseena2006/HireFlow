import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'

const moveStage = vi.fn()
const toast = { success: vi.fn(), error: vi.fn(), info: vi.fn() }
vi.mock('../api/applications', () => ({ applicationsApi: { moveStage: (...a) => moveStage(...a) } }))
vi.mock('../context/ToastContext', () => ({ useToast: () => toast }))

import PipelineBoard from '../components/pipeline/PipelineBoard'

const stage = (code, name, order) => ({ code, name, displayOrder: order, color: '#6366f1', active: true })
const card = { applicationId: 11, candidateId: 5, candidateName: 'Asha Rao', email: 'a@x.com', location: 'Pune', skills: ['Java'], jobId: 1, jobTitle: 'Backend Engineer', recruiter: { id: 2, fullName: 'R' }, appliedAt: '2026-11-01T00:00:00Z', stageEnteredAt: '2026-11-01T00:00:00Z', secondsInStage: 86400 * 3 }
const columns = () => [
  { stage: stage('APPLIED', 'Applied', 1), count: 1, cards: [card] },
  { stage: stage('SCREENING', 'Screening', 2), count: 0, cards: [] },
  { stage: stage('REJECTED', 'Rejected', 6), count: 0, cards: [] },
]
const setup = () => render(<MemoryRouter><PipelineBoard columns={columns()} /></MemoryRouter>)

describe('PipelineBoard', () => {
  beforeEach(() => { moveStage.mockReset(); toast.error.mockReset(); toast.success.mockReset() })

  it('shows candidate counts per stage and time in stage', () => {
    setup()
    expect(screen.getByTestId('count-APPLIED')).toHaveTextContent('1')
    expect(screen.getByTestId('count-SCREENING')).toHaveTextContent('0')
    expect(screen.getByText('3 days')).toBeInTheDocument()
  })

  it('moves a card, calls the stage API and updates the counts', async () => {
    moveStage.mockResolvedValue({})
    setup()
    await userEvent.selectOptions(screen.getByLabelText('Move Asha Rao to stage'), 'SCREENING')
    await waitFor(() => expect(moveStage).toHaveBeenCalledWith(11, 'SCREENING', undefined))
    expect(within(screen.getByTestId('column-SCREENING')).getByText('Asha Rao')).toBeInTheDocument()
    expect(screen.getByTestId('count-APPLIED')).toHaveTextContent('0')
    expect(screen.getByTestId('count-SCREENING')).toHaveTextContent('1')
  })

  it('rolls the card back and shows an error when the API fails', async () => {
    moveStage.mockRejectedValue({ response: { data: { message: 'Not allowed' } } })
    setup()
    await userEvent.selectOptions(screen.getByLabelText('Move Asha Rao to stage'), 'SCREENING')
    await waitFor(() => expect(toast.error).toHaveBeenCalledWith('Not allowed'))
    expect(within(screen.getByTestId('column-APPLIED')).getByText('Asha Rao')).toBeInTheDocument()
    expect(screen.getByTestId('count-SCREENING')).toHaveTextContent('0')
  })

  it('asks for an optional reason before rejecting', async () => {
    moveStage.mockResolvedValue({})
    setup()
    await userEvent.selectOptions(screen.getByLabelText('Move Asha Rao to stage'), 'REJECTED')
    expect(moveStage).not.toHaveBeenCalled()
    await userEvent.type(screen.getByLabelText(/reason/i), 'Not a fit')
    await userEvent.click(screen.getByRole('button', { name: 'Reject' }))
    await waitFor(() => expect(moveStage).toHaveBeenCalledWith(11, 'REJECTED', 'Not a fit'))
  })
})
