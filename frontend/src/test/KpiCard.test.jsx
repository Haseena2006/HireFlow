import { render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

vi.mock('../hooks/useCountUp', () => ({ useCountUp: (t) => t }))
import KpiCard from '../components/ui/KpiCard'

describe('KpiCard', () => {
  it('shows the label, value and suffix', () => {
    render(<KpiCard label="Hiring conversion" value={12.5} decimals={1} suffix="%" />)
    expect(screen.getByText('Hiring conversion')).toBeInTheDocument()
    expect(screen.getByText('12.5')).toBeInTheDocument()
    expect(screen.getByText('%')).toBeInTheDocument()
  })
  it('shows a dash when the value is not available', () => {
    render(<KpiCard label="Avg. time to hire" value={undefined} />)
    expect(screen.getByText('—')).toBeInTheDocument()
  })
})
