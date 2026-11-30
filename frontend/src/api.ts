export type Employee = {
  id: string
  firstName: string
  lastName: string
  skills: string[]
  weeklyHourLimit: number
  availabilityConfirmed: boolean
  availabilities: Availability[]
  preferences: Preference[]
  experiencedSiteIds: string[]
}
export type Availability = { date: string; startTime: string; endTime: string; blocked: boolean }
export type Preference = { date: string; kind: string; value: string }
export type Site = {
  id: string; name: string; customer: string; address: string; date: string
  startTime: string; endTime: string; estimatedDurationMinutes: number
  requiredEmployees: number; requiredSkills: string[]; instructions: string
}
export type Shift = {
  id: string; employeeId: string; siteId: string; date: string
  startTime: string; endTime: string; status: string; notes?: string
  rearrangementRequired: boolean
}
export type PlanIssue = {
  code: string; severity: string; title: string; description: string
  siteId?: string; employeeId?: string; date?: string
  startTime?: string; endTime?: string
}
export type Plan = {
  shifts: Shift[]; issues: PlanIssue[]; employeeHours: Record<string, number>
  fulfilledPreferences: Record<string, number>; complete: boolean; message: string
}

async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const response = await fetch(`/api${path}`, {
    headers: { 'Content-Type': 'application/json', ...(options?.headers || {}) },
    ...options,
  })
  if (!response.ok) {
    const body = await response.json().catch(() => null)
    throw new Error(body?.issues?.map((i: PlanIssue) => i.description).join(' ') || 'Palvelin ei onnistunut suorittamaan toimintoa.')
  }
  if (response.status === 204) return undefined as T
  const text = await response.text()
  return text ? JSON.parse(text) : undefined as T
}

export const api = {
  employees: () => request<Employee[]>('/employees'),
  sites: () => request<Site[]>('/sites'),
  shifts: () => request<Shift[]>('/shifts'),
  updateAvailability: (id: string, availabilities: Availability[], preferences: Preference[]) =>
    request<Employee>(`/employees/${id}/availability`, { method: 'PUT', body: JSON.stringify({ availabilities, preferences }) }),
  updateSite: (id: string, body: Partial<Site>) =>
    request<Site>(`/sites/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  optimize: () => request<Plan>('/optimize', { method: 'POST' }),
  updateShift: (id: string, body: object) =>
    request<void>(`/shifts/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  addShift: (body: object) => request<void>('/shifts', { method: 'POST', body: JSON.stringify(body) }),
  deleteShift: (id: string) => request<void>(`/shifts/${id}`, { method: 'DELETE' }),
  approve: () => request<{ status: string }>('/approve', { method: 'POST' }),
  publish: () => request<{ status: string }>('/publish', { method: 'POST' }),
  markAbsence: (id: string) => request<Employee>(`/employees/${id}/absence`, { method: 'POST' }),
}
