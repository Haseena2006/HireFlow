import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import StarRating from '../components/ui/StarRating'

describe('StarRating', () => {
  it('calls onChange with the clicked star', async () => {
    const onChange = vi.fn()
    render(<StarRating value={2} onChange={onChange} label="Technical" />)
    await userEvent.click(screen.getByRole('radio', { name: '4 stars' }))
    expect(onChange).toHaveBeenCalledWith(4)
  })
  it('marks the current value as checked', () => {
    render(<StarRating value={3} onChange={() => {}} />)
    expect(screen.getByRole('radio', { name: '3 stars' })).toHaveAttribute('aria-checked', 'true')
  })
  it('is not interactive when read-only', () => {
    render(<StarRating value={5} readOnly />)
    expect(screen.queryAllByRole('radio')).toHaveLength(0)
    expect(screen.getByRole('img', { name: /5 of 5/ })).toBeInTheDocument()
  })
})
