export const ROLES = { ADMIN: 'ADMIN', RECRUITER: 'RECRUITER', INTERVIEWER: 'INTERVIEWER' }

export const EMPLOYMENT_TYPES = [
  { value: 'FULL_TIME', label: 'Full time' },
  { value: 'PART_TIME', label: 'Part time' },
  { value: 'INTERNSHIP', label: 'Internship' },
  { value: 'CONTRACT', label: 'Contract' },
  { value: 'REMOTE', label: 'Remote' },
]
export const EXPERIENCE_LEVELS = [
  { value: 'ENTRY', label: 'Entry' },
  { value: 'JUNIOR', label: 'Junior' },
  { value: 'MID', label: 'Mid' },
  { value: 'SENIOR', label: 'Senior' },
  { value: 'LEAD', label: 'Lead' },
]
export const JOB_STATUSES = ['DRAFT', 'PUBLISHED', 'PAUSED', 'CLOSED']
export const INTERVIEW_TYPES = [
  { value: 'ONLINE', label: 'Online' },
  { value: 'OFFLINE', label: 'In person' },
  { value: 'PHONE', label: 'Phone' },
]
export const INTERVIEW_STATUSES = ['SCHEDULED', 'COMPLETED', 'CANCELLED']
export const RECOMMENDATIONS = [
  { value: 'STRONG_YES', label: 'Strong yes', tone: 'green' },
  { value: 'YES', label: 'Yes', tone: 'teal' },
  { value: 'MAYBE', label: 'Maybe', tone: 'amber' },
  { value: 'NO', label: 'No', tone: 'red' },
]
export const STAGE_CODES = ['APPLIED', 'SCREENING', 'SHORTLISTED', 'INTERVIEW', 'SELECTED', 'REJECTED', 'HIRED']

export const label = (list, value) => list.find((i) => i.value === value)?.label ?? value
export const humanize = (v) => (v ? v.toString().toLowerCase().replace(/_/g, ' ').replace(/^\w/, (c) => c.toUpperCase()) : '')
