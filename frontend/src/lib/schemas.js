import { z } from 'zod'

export const loginSchema = z.object({
  email: z.string().trim().min(1, 'Enter your email').email('Enter a valid email address'),
  password: z.string().min(1, 'Enter your password'),
})

export const passwordRule = z
  .string()
  .min(8, 'Use at least 8 characters')
  .regex(/[A-Za-z]/, 'Include at least one letter')
  .regex(/\d/, 'Include at least one number')

export const registerSchema = z.object({
  fullName: z.string().trim().min(2, 'Enter your full name').max(120),
  email: z.string().trim().min(1, 'Enter your email').email('Enter a valid email address'),
  password: passwordRule,
  role: z.enum(['RECRUITER', 'INTERVIEWER']),
})

export const emptyToNull = (v) => (v === '' || v === undefined || Number.isNaN(v) ? null : v)
const optionalNumber = z.preprocess(emptyToNull, z.coerce.number({ invalid_type_error: 'Enter a number' }).nonnegative('Must be 0 or more').nullable())
const optionalUrl = z
  .string()
  .trim()
  .refine((v) => v === '' || /^https?:\/\/\S+$/i.test(v), 'Enter a full URL starting with http:// or https://')

export const jobSchema = z
  .object({
    title: z.string().trim().min(3, 'Enter a job title (3+ characters)').max(160),
    department: z.string().trim().min(2, 'Enter a department').max(100),
    location: z.string().trim().min(2, 'Enter a location').max(120),
    employmentType: z.enum(['FULL_TIME', 'PART_TIME', 'INTERNSHIP', 'CONTRACT', 'REMOTE']),
    experienceLevel: z.enum(['ENTRY', 'JUNIOR', 'MID', 'SENIOR', 'LEAD']),
    salaryMin: optionalNumber,
    salaryMax: optionalNumber,
    salaryCurrency: z.string().trim().length(3, 'Use a 3-letter currency code').toUpperCase(),
    description: z.string().trim().min(20, 'Describe the role in at least 20 characters'),
    requiredSkills: z.string().trim(),
    responsibilities: z.string().trim().optional(),
    requirements: z.string().trim().optional(),
    closingDate: z.string().optional(),
    recruiterId: z.string().optional(),
  })
  .refine((v) => v.salaryMin == null || v.salaryMax == null || v.salaryMin <= v.salaryMax, {
    path: ['salaryMax'],
    message: 'Maximum salary must be at least the minimum',
  })

export const candidateSchema = z.object({
  fullName: z.string().trim().min(2, 'Enter the full name').max(120),
  email: z.string().trim().min(1, 'Enter an email').email('Enter a valid email address'),
  phone: z.string().trim().max(30).optional(),
  location: z.string().trim().max(120).optional(),
  skills: z.string().trim().optional(),
  experienceYears: z.preprocess(emptyToNull, z.coerce.number({ invalid_type_error: 'Enter a number' }).min(0, 'Must be 0 or more').max(60, 'Must be 60 or less').nullable()),
  education: z.string().trim().max(255).optional(),
  linkedinUrl: optionalUrl,
  portfolioUrl: optionalUrl,
  jobId: z.string().optional(),
})

export const feedbackSchema = z.object({
  technicalRating: z.number().int().min(1, 'Rate technical skills').max(5),
  communicationRating: z.number().int().min(1, 'Rate communication').max(5),
  problemSolvingRating: z.number().int().min(1, 'Rate problem solving').max(5),
  overallRating: z.number().int().min(1, 'Give an overall rating').max(5),
  strengths: z.string().trim().max(2000).optional(),
  improvements: z.string().trim().max(2000).optional(),
  recommendation: z.enum(['STRONG_YES', 'YES', 'MAYBE', 'NO'], { errorMap: () => ({ message: 'Choose a recommendation' }) }),
})

export const interviewSchema = z
  .object({
    applicationId: z.string().optional(),
    interviewerId: z.string().min(1, 'Choose an interviewer'),
    interviewDate: z.string().min(1, 'Choose a date'),
    startTime: z.string().min(1, 'Set a start time'),
    endTime: z.string().min(1, 'Set an end time'),
    type: z.enum(['ONLINE', 'OFFLINE', 'PHONE']),
    meetingLink: z.string().trim().refine((v) => v === '' || /^https?:\/\/\S+$/i.test(v), 'Enter a full URL starting with http:// or https://'),
    location: z.string().trim().max(255).optional(),
    notes: z.string().trim().max(2000).optional(),
    reason: z.string().trim().max(500).optional(),
  })
  .refine((v) => !v.startTime || !v.endTime || v.endTime > v.startTime, { path: ['endTime'], message: 'End time must be after the start time' })

export const changePasswordSchema = z
  .object({
    currentPassword: z.string().min(1, 'Enter your current password'),
    newPassword: passwordRule,
    confirm: z.string(),
  })
  .refine((v) => v.newPassword === v.confirm, { path: ['confirm'], message: 'Passwords do not match' })
