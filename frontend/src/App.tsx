import { useEffect, useState } from 'react'
import { AlertTriangle, CalendarDays, CheckCircle2, Clock3, MapPin, Sparkles, Trash2, UserRound } from 'lucide-react'
import { api, type Employee, type Plan, type Preference, type Shift, type Site } from './api'

/** Muuntaa kellonaikojen erotuksen näytettäväksi desimaalituntimääräksi. */
function shiftHours(shift: Shift) {
  const toMinutes = (time: string) => Number(time.slice(0, 2)) * 60 + Number(time.slice(3, 5))
  return ((toMinutes(shift.endTime) - toMinutes(shift.startTime)) / 60).toFixed(1)
}

/** Sovelluksen juurikomponentti: lataa yhteisen datan ja vaihtaa roolinäkymää. */
function App() {
  const [role, setRole] = useState<'manager' | 'employee'>('manager')
  const [employees, setEmployees] = useState<Employee[]>([])
  const [sites, setSites] = useState<Site[]>([])
  const [shifts, setShifts] = useState<Shift[]>([])
  const [plan, setPlan] = useState<Plan | null>(null)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')

  // Kaikille näkymille yhteinen alkulataus, jotta työntekijä- ja kohdetiedot pysyvät yhtenäisinä.
  const load = async () => {
    const [emps, s, sh] = await Promise.all([api.employees(), api.sites(), api.shifts()])
    setEmployees(emps); setSites(s); setShifts(sh)
  }
  // Käynnistyksessä haetaan nykytila palvelimelta; latausvirhe näytetään sivulla.
  useEffect(() => { load().catch(e => setError(e.message)) }, [])

  /** Pyytää uuden optimointituloksen ja päivittää sekä ehdotuksen että vuorolistan. */
  const runOptimize = async () => {
    setError(''); setNotice('')
    try {
      const result = await api.optimize()
      setPlan(result); setShifts(result.shifts)
      setNotice(result.message)
      return true
    } catch (e) {
      setError((e as Error).message)
      return false
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3">
          <div className="flex items-center gap-3">
            <div className="grid h-10 w-10 place-items-center rounded-xl bg-cyan-700 text-white"><Sparkles size={20} /></div>
            <div><div className="font-bold">SiivousPlan</div><div className="text-xs text-slate-500">Työvuorosuunnittelu</div></div>
          </div>
          <div className="flex rounded-lg bg-slate-100 p-1 text-sm">
            <button onClick={() => setRole('manager')} className={`rounded-md px-3 py-2 ${role === 'manager' ? 'bg-white shadow text-cyan-800' : 'text-slate-500'}`}>Esihenkilö</button>
            <button onClick={() => setRole('employee')} className={`rounded-md px-3 py-2 ${role === 'employee' ? 'bg-white shadow text-cyan-800' : 'text-slate-500'}`}>Työntekijä</button>
          </div>
        </div>
      </header>

      {notice && <div className="mx-auto mt-4 max-w-7xl px-4"><div className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800"><CheckCircle2 className="mr-2 inline" size={17}/>{notice}</div></div>}
      {error && <div className="mx-auto mt-4 max-w-7xl px-4"><div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800"><AlertTriangle className="mr-2 inline" size={17}/>{error}</div></div>}

      {role === 'employee'
        ? <EmployeeView employees={employees} sites={sites} shifts={shifts} reload={load} setNotice={setNotice} setError={setError} />
        : <ManagerView employees={employees} sites={sites} shifts={shifts} plan={plan} setNotice={setNotice} setError={setError} reload={load} runOptimize={runOptimize} />}
    </div>
  )
}

/** Työntekijän oma näkymä: saatavuuden muokkaus ja julkaistujen vuorojen katselu. */
function EmployeeView({ employees, sites, shifts, reload, setNotice, setError }: {
  employees: Employee[]; sites: Site[]; shifts: Shift[]; reload: () => Promise<void>
  setNotice: (v: string) => void; setError: (v: string) => void
}) {
  const [selected, setSelected] = useState(employees[0]?.id || '')
  const [draft, setDraft] = useState<Employee | null>(null)

  useEffect(() => {
    const employee = employees.find(e => e.id === selected) || employees[0]
    // Lomake käyttää kopiota, jotta keskeneräiset muutokset eivät muuta ladattua dataa.
    setDraft(employee ? {
      ...employee,
      availabilities: employee.availabilities.map(a => ({ ...a })),
      preferences: employee.preferences.map(p => ({ ...p })),
      skills: [...employee.skills],
      experiencedSiteIds: [...employee.experiencedSiteIds],
    } : null)
  }, [employees, selected])

  const employee = draft

  /** Kääntää valitun päivän esteen päälle tai pois luonnoksessa. */
  const toggleBlocked = (index: number) => {
    if (!employee) return
    setDraft({
      ...employee,
      availabilities: employee.availabilities.map((a, i) =>
        i === index ? { ...a, blocked: !a.blocked } : a),
    })
  }

  /** Korvaa saman päivän samantyyppisen toiveen uudella valinnalla. */
  const setPreference = (date: string, kind: 'DAY' | 'DAY_OFF' | 'SHIFT', value: string) => {
    if (!employee) return
    const preferences: Preference[] = employee.preferences.filter(p =>
      !(p.date === date && (kind === 'SHIFT' ? p.kind === 'SHIFT' : p.kind === kind ||
        (kind === 'DAY' && p.kind === 'DAY_OFF') ||
        (kind === 'DAY_OFF' && p.kind === 'DAY'))))
    preferences.push({ date, kind, value })
    setDraft({ ...employee, preferences })
  }

  /** Poistaa valitun päivän päivä- tai vuorotoiveen luonnoksesta. */
  const removePreference = (date: string, kind: 'DAY' | 'DAY_OFF' | 'SHIFT') => {
    if (!employee) return
    setDraft({
      ...employee,
      preferences: employee.preferences.filter(p =>
        !(p.date === date && (
          kind === 'SHIFT' ? p.kind === 'SHIFT' :
          p.kind === 'DAY' || p.kind === 'DAY_OFF'))),
    })
  }

  /** Päivittää saatavuusikkunan alku- tai loppuajan valitulle päivälle. */
  const updateAvailabilityTime = (
    index: number,
    field: 'startTime' | 'endTime',
    value: string,
  ) => {
    if (!employee) return
    setDraft({
      ...employee,
      availabilities: employee.availabilities.map((a, i) =>
        i === index ? { ...a, [field]: `${value}:00` } : a),
    })
  }

  /** Tallentaa luonnoksen palvelimelle ja lataa tallennetun tilan takaisin. */
  const submit = async () => {
    if (!employee) return
    setError('')
    try {
      await api.updateAvailability(employee.id, employee.availabilities, employee.preferences)
      await reload()
      setNotice('Saatavuus-, poissaolo- ja työtoiveet on vastaanotettu. Kiitos ilmoituksesta!')
    } catch (e) { setError((e as Error).message) }
  }

  if (!employee) return <main className="p-6">Ladataan...</main>
  const published = shifts.filter(s => s.employeeId === employee.id && s.status === 'PUBLISHED')
  return (
    <main className="mx-auto max-w-3xl px-4 py-6">
      <div className="mb-5 flex items-center gap-3">
        <div className="grid h-12 w-12 place-items-center rounded-full bg-cyan-100 text-cyan-800"><UserRound /></div>
        <div><p className="text-sm text-slate-500">Oma työvuoronäkymä</p><h1 className="text-xl font-bold">{employee.firstName} {employee.lastName}</h1></div>
      </div>
      <label className="mb-3 block text-sm font-semibold">Valitse työntekijä</label>
      <select value={employee.id} onChange={e => setSelected(e.target.value)} className="input mb-5 w-full">
        {employees.map(e => <option key={e.id} value={e.id}>{e.firstName} {e.lastName}</option>)}
      </select>

      <section className="card mb-5">
        <h2 className="mb-1 text-lg font-bold">Saatavuus, poissaolot ja työtoiveet</h2>
        <p className="mb-4 text-sm text-slate-500">Merkitse poissaolot esteiksi ja anna haluamasi työ- tai vapaapäivätoiveet.</p>
        <div className="space-y-2">
          {employee.availabilities.map((a, i) => {
            const dayPreference = employee.preferences.find(p =>
              p.date === a.date && (p.kind === 'DAY' || p.kind === 'DAY_OFF'))
            const shiftPreference = employee.preferences.find(p =>
              p.date === a.date && p.kind === 'SHIFT')
            return (
              <div key={a.date} className={`rounded-lg border p-3 ${a.blocked ? 'border-red-200 bg-red-50' : 'border-slate-200'}`}>
                <div className="flex items-center justify-between gap-3">
                  <span className="font-medium">{new Date(a.date).toLocaleDateString('fi-FI', { weekday: 'short', day: 'numeric', month: 'numeric' })}</span>
                  <label className="flex items-center gap-2 text-sm">
                    <input type="checkbox" checked={a.blocked} onChange={() => toggleBlocked(i)} className="h-5 w-5 accent-red-600" />
                    {a.blocked ? 'Poissaolo / este' : 'Saatavilla'}
                  </label>
                </div>
                <div className="mt-3 grid gap-2 sm:grid-cols-3">
                  <select
                    value={dayPreference?.kind === 'DAY_OFF' ? 'DAY_OFF' : dayPreference?.kind === 'DAY' ? 'DAY' : ''}
                    onChange={e => e.target.value
                      ? setPreference(a.date, e.target.value as 'DAY' | 'DAY_OFF',
                          e.target.value === 'DAY' ? 'Toivottu työpäivä' : 'Toivottu vapaapäivä')
                      : removePreference(a.date, 'DAY')}
                    disabled={a.blocked}
                    className="input w-full text-sm"
                  >
                    <option value="">Ei päivätoivetta</option>
                    <option value="DAY">Toivottu työpäivä</option>
                    <option value="DAY_OFF">Toivottu vapaapäivä</option>
                  </select>
                  <select
                    value={shiftPreference?.value || ''}
                    onChange={e => e.target.value
                      ? setPreference(a.date, 'SHIFT', e.target.value)
                      : removePreference(a.date, 'SHIFT')}
                    disabled={a.blocked}
                    className="input w-full text-sm"
                  >
                    <option value="">Ei vuorotoivetta</option>
                    <option value="Aamuvuoro">Aamuvuoro</option>
                    <option value="Iltavuoro">Iltavuoro</option>
                  </select>
                  <div className="flex items-center gap-1">
                    <input
                      type="time"
                      value={a.startTime.slice(0,5)}
                      onChange={e => updateAvailabilityTime(i, 'startTime', e.target.value)}
                      disabled={a.blocked}
                      className="input w-full text-sm"
                      aria-label={`${a.date} aloitusaika`}
                    />
                    <input
                      type="time"
                      value={a.endTime.slice(0,5)}
                      onChange={e => updateAvailabilityTime(i, 'endTime', e.target.value)}
                      disabled={a.blocked}
                      className="input w-full text-sm"
                      aria-label={`${a.date} lopetusaika`}
                    />
                  </div>
                </div>
              </div>
            )
          })}
        </div>
      </section>

      <button onClick={submit} className="btn-primary w-full">Vahvista saatavuus ja toiveet</button>

      <section className="mt-8">
        <h2 className="mb-3 text-lg font-bold">Julkaistut työvuorot</h2>
        {published.length === 0
          ? <div className="card text-sm text-slate-500">Ei vielä julkaistuja työvuoroja.</div>
          : published.map(s => {
              const site = sites.find(x => x.id === s.siteId)
              return <article key={s.id} className="card mb-3 border-l-4 border-l-cyan-700">
                <h3 className="font-bold">{site?.name}</h3>
                <p className="mt-1 flex items-center gap-2 text-sm text-slate-600"><CalendarDays size={16}/>{s.date} <Clock3 size={16}/>{s.startTime.slice(0,5)}–{s.endTime.slice(0,5)}</p>
                <p className="mt-2 flex items-start gap-2 text-sm"><MapPin size={16} className="mt-0.5"/>{site?.address}</p>
                <p className="mt-3 rounded-md bg-slate-50 p-3 text-sm">{site?.instructions}</p>
              </article>
            })}
      </section>
    </main>
  )
}

/** Esihenkilön vaiheittainen näkymä lähtötiedoista ehdotuksen julkaisuun. */
function ManagerView({ employees, sites, shifts, plan, setNotice, setError, reload, runOptimize }: {
  employees: Employee[]; sites: Site[]; shifts: Shift[]; plan: Plan | null
  setNotice: (v: string) => void; setError: (v: string) => void
  reload: () => Promise<void>; runOptimize: () => Promise<boolean>
}) {
  const [step, setStep] = useState(1)
  const missing = employees.filter(e => !e.availabilityConfirmed)
  const [inputSection, setInputSection] = useState<'availability' | 'sites'>('availability')
  const [validationModal, setValidationModal] = useState<string[] | null>(null)
  const [timeDrafts, setTimeDrafts] = useState<Record<string, { startTime: string; endTime: string }>>({})
  const [markedAbsentIds, setMarkedAbsentIds] = useState<Set<string>>(new Set())

  /** Tallentaa yhden kohteen muokatun kentän ja päivittää listan palvelimelta. */
  const updateSite = async (site: Site, field: keyof Site, value: string | number) => {
    try {
      const body = { ...site, [field]: value }
      await api.updateSite(site.id, body)
      await reload(); setNotice('Siivouskohteen tiedot tallennettiin.')
    } catch (e) { setError((e as Error).message) }
  }
  /** Vaihtaa vuoron työntekijää; backend hylkää säännöt rikkovat muutokset. */
  const editShift = async (shift: Shift, value: string) => {
    setError('')
    try {
      await api.updateShift(shift.id, { employeeId: value, siteId: shift.siteId, date: shift.date,
        startTime: shift.startTime, endTime: shift.endTime, notes: shift.notes })
      await reload(); setNotice('Työntekijä vaihdettiin.')
    } catch (e) {
      const message = (e as Error).message
      setValidationModal([message])
      setError(message)
    }
  }
  /** Poistaa vuoron ja hakee palvelimella olevan suunnitelman uudelleen. */
  const deleteShift = async (id: string) => {
    await api.deleteShift(id); await reload(); setNotice('Työvuoro poistettiin.')
  }
  /** Päivittää molemmat kellonajat yhdellä validointioperaatiolla välivaiheiden välttämiseksi. */
  const saveShiftTime = async (shift: Shift) => {
    const draft = timeDrafts[shift.id]
    if (!draft) return
    setError('')
    try {
      await api.updateShift(shift.id, {
        employeeId: shift.employeeId,
        siteId: shift.siteId,
        date: shift.date,
        startTime: `${draft.startTime}:00`,
        endTime: `${draft.endTime}:00`,
        notes: shift.notes,
      })
      setTimeDrafts(current => {
        const next = { ...current }
        delete next[shift.id]
        return next
      })
      await reload()
      setNotice('Työvuoron aika päivitettiin.')
    } catch (e) {
      const message = (e as Error).message
      setValidationModal([message])
      setError(message)
    }
  }
  /** Hyväksyy suunnitelman vasta backendin validoinnin jälkeen. */
  const approve = async () => {
    setError('')
    try {
      await api.approve()
      await reload()
      setNotice('Suunnitelma hyväksyttiin. Voit nyt julkaista vuorot.')
      return true
    } catch (e) {
      setError((e as Error).message)
      return false
    }
  }
  /** Julkaisee hyväksytyt vuorot työntekijänäkymään. */
  const publish = async () => {
    setError('')
    try { await api.publish(); await reload(); setNotice('Työvuorot julkaistiin työntekijöille.') }
    catch (e) { setError((e as Error).message) }
  }

  return (
    <main className="mx-auto max-w-7xl px-4 py-6">
      {validationModal && <div className="fixed inset-0 z-50 grid place-items-center bg-slate-950/40 p-4" role="dialog" aria-modal="true" aria-labelledby="validation-title">
        <div className="w-full max-w-md rounded-xl border border-red-200 bg-white p-5 shadow-xl">
          <div className="flex items-start gap-3">
            <AlertTriangle className="mt-0.5 shrink-0 text-red-600" size={22}/>
            <div>
              <h2 id="validation-title" className="text-lg font-bold text-slate-900">Muutos ei ole mahdollinen</h2>
              <div className="mt-2 space-y-2 text-sm text-red-800">
                {validationModal.map((message, i) => <p key={i}>{message}</p>)}
              </div>
            </div>
          </div>
          <div className="mt-5 flex justify-end">
            <button type="button" onClick={() => setValidationModal(null)} className="btn-primary">Sulje ja korjaa</button>
          </div>
        </div>
      </div>}
      <div className="mb-6 flex items-center justify-between">
        <div><p className="text-sm text-slate-500">Suunnittelujakso</p><h1 className="text-2xl font-bold">7.–13. joulukuuta 2026</h1></div>
      </div>

      <nav className="mb-6 grid grid-cols-3 gap-2">
        {['Lähtötiedot','Ehdotus ja tarkistus','Julkaisu'].map((label,i) => (
          <button key={label} onClick={() => setStep(i+1)} className={`rounded-lg border px-3 py-3 text-left text-sm ${step===i+1?'border-cyan-700 bg-cyan-50 font-bold text-cyan-900':'border-slate-200 bg-white text-slate-500'}`}>
            <span className="mr-2 inline-grid h-6 w-6 place-items-center rounded-full bg-white text-xs">{i+1}</span>{label}
          </button>
        ))}
      </nav>

      {/* Vaihe 1: lähtötiedot; optimointi käynnistyy vasta esihenkilön painikkeesta. */}
      {step === 1 && <section>
        <div className="mb-4 flex gap-2">
          <button onClick={() => setInputSection('availability')} className={`rounded-lg px-4 py-2 text-sm font-semibold ${inputSection === 'availability' ? 'bg-cyan-800 text-white' : 'border border-slate-200 bg-white'}`}>Työntekijöiden saatavuus</button>
          <button onClick={() => setInputSection('sites')} className={`rounded-lg px-4 py-2 text-sm font-semibold ${inputSection === 'sites' ? 'bg-cyan-800 text-white' : 'border border-slate-200 bg-white'}`}>Siivouskohteiden tarpeet</button>
        </div>

        {inputSection === 'availability' && <>
          <div className="grid gap-4 md:grid-cols-3">
            {employees.map(e => <article key={e.id} className="card">
              <div className="flex items-start justify-between"><div><h3 className="font-bold">{e.firstName} {e.lastName}</h3><p className="text-sm text-slate-500">{e.skills.join(', ')}</p></div>
                {e.availabilityConfirmed ? <CheckCircle2 className="text-emerald-600" size={20}/> : <AlertTriangle className="text-amber-600" size={20}/>}
              </div>
              <p className={`mt-3 text-sm ${e.availabilityConfirmed?'text-emerald-700':'text-amber-700'}`}>{e.availabilityConfirmed?'Saatavuus vahvistettu':'Saatavuustiedot puuttuvat'}</p>
              {!e.availabilityConfirmed && (
                markedAbsentIds.has(e.id)
                  ? <p className="mt-3 text-sm font-semibold text-slate-500">Merkitty poissaolevaksi</p>
                  : <button
                      onClick={async()=>{
                        await api.markAbsence(e.id)
                        setMarkedAbsentIds(current => new Set(current).add(e.id))
                        await reload()
                        setNotice(`${e.firstName} merkitty poissaolevaksi. Hänen vuoronsa poistettiin.`)
                      }}
                      className="mt-3 text-sm font-semibold text-cyan-800"
                    >
                      Merkitse poissaolevaksi
                    </button>
              )}
            </article>)}
          </div>
          {missing.length > 0 && <div className="mt-4 rounded-lg border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900"><strong>{missing.length} työntekijällä</strong> puuttuu vahvistettu saatavuus. Sovellus käyttää optimoinnissa vain vahvistettuja saatavuuksia.</div>}
        </>}

        {inputSection === 'sites' && <div className="grid gap-4 lg:grid-cols-2">
          {sites.map(site => <article key={site.id} className="card">
            <div className="flex justify-between"><div><h3 className="font-bold">{site.name}</h3><p className="text-sm text-slate-500">{site.customer} · {site.address}</p></div><span className="rounded-full bg-cyan-50 px-3 py-1 text-sm font-bold text-cyan-800">{site.requiredEmployees} hlöä</span></div>
            <div className="mt-4 grid grid-cols-2 gap-3 text-sm">
              <label>Päivä<input type="date" value={site.date} onChange={e=>updateSite(site,'date',e.target.value)} className="input mt-1 w-full"/></label>
              <label>Tarvitaan<input type="number" min="1" value={site.requiredEmployees} onChange={e=>updateSite(site,'requiredEmployees',Number(e.target.value))} className="input mt-1 w-full"/></label>
              <label>Aloitus<input type="time" value={site.startTime.slice(0,5)} onChange={e=>updateSite(site,'startTime',e.target.value+':00')} className="input mt-1 w-full"/></label>
              <label>Lopetus<input type="time" value={site.endTime.slice(0,5)} onChange={e=>updateSite(site,'endTime',e.target.value+':00')} className="input mt-1 w-full"/></label>
            </div>
            <p className="mt-3 text-sm text-slate-500">Vaadittu osaaminen: {site.requiredSkills.join(', ')}</p>
          </article>)}
        </div>}

        <button onClick={async () => { if (await runOptimize()) setStep(2) }} className="btn-primary mt-5"><Sparkles size={17}/>Muodosta työvuoroehdotus</button>
      </section>}

      {/* Vaihe 2: ehdotusta voi tarkistaa ja muokata ennen hyväksyntää. */}
      {step === 2 && <section>
        <div className="card mb-4 flex items-center justify-between">
          <div><h2 className="font-bold">Työvuoroehdotus</h2><p className="text-sm text-slate-500">Tarkista vuorot, muutokset, tuntimäärät ja ongelmat.</p></div>
          <button onClick={runOptimize} className="btn-secondary"><Sparkles size={17}/>Optimoi uudelleen</button>
        </div>
        {plan?.issues && plan.issues.length > 0 && <div className="mb-4 space-y-2">
          {plan.issues.map((issue,i)=><div key={i} className="rounded-lg border border-amber-200 bg-amber-50 p-4"><div className="font-bold text-amber-900">{issue.title}</div><p className="text-sm text-amber-800">{issue.description}</p></div>)}
        </div>}
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead><tr className="border-b text-slate-500"><th className="p-3">Työntekijä</th><th>Kohde</th><th>Päivä</th><th>Aika</th><th>Tunnit</th><th>Muutos</th></tr></thead>
            <tbody>{shifts.map(s=>{
              const site=sites.find(x=>x.id===s.siteId)
              const employee=employees.find(x=>x.id===s.employeeId)
              const preferences=employee?.preferences.filter(p => p.date === s.date) || []
              const dayPreference=preferences.find(p => p.kind === 'DAY' || p.kind === 'DAY_OFF')
              const shiftPreference=preferences.find(p => p.kind === 'SHIFT')
              const preferenceText=[
                dayPreference?.kind === 'DAY_OFF' ? 'Työntekijä on toivonut vapaapäivää tähän päivään'
                  : dayPreference?.kind === 'DAY' ? 'Työntekijä on toivonut työpäivää tähän päivään' : '',
                shiftPreference?.value ? `Toivottu vuoro: ${shiftPreference.value}` : '',
              ].filter(Boolean).join(' · ')
              const timeDraft = timeDrafts[s.id] || {
                startTime: s.startTime.slice(0,5),
                endTime: s.endTime.slice(0,5),
              }
              return <tr key={s.id} className="border-b last:border-0">
                <td className="p-3">
                  <select value={s.employeeId} onChange={e=>editShift(s,e.target.value)} className="input min-w-36"><option value="">Valitse</option>{employees.map(x=><option key={x.id} value={x.id}>{x.firstName} {x.lastName}</option>)}</select>
                  {preferenceText && <p className={`mt-2 max-w-48 text-xs ${dayPreference?.kind === 'DAY_OFF' ? 'font-semibold text-amber-700' : 'text-slate-500'}`}>{preferenceText}</p>}
                </td>
                <td>{site?.name}</td><td>{s.date}</td>
                <td className="py-3">
                  <div className="flex gap-1">
                    <input type="time" value={timeDraft.startTime} onChange={e=>setTimeDrafts(current=>({...current,[s.id]:{startTime:e.target.value,endTime:timeDraft.endTime}}))} className="input w-24"/>
                    <input type="time" value={timeDraft.endTime} onChange={e=>setTimeDrafts(current=>({...current,[s.id]:{startTime:timeDraft.startTime,endTime:e.target.value}}))} className="input w-24"/>
                    {timeDrafts[s.id] && <button onClick={()=>saveShiftTime(s)} className="rounded-md border border-cyan-700 px-2 text-xs font-semibold text-cyan-800">Tallenna</button>}
                  </div>
                </td>
                <td>{shiftHours(s)}</td>
                <td><button onClick={()=>deleteShift(s.id)} aria-label="Poista työvuoro" className="rounded p-2 text-red-600 hover:bg-red-50"><Trash2 size={17}/></button></td>
              </tr>
            })}</tbody>
          </table>
          {shifts.length===0&&<p className="p-6 text-center text-slate-500">Ei työvuoroja. Muodosta ehdotus lähtötiedoista.</p>}
        </div>
        {plan && <div className="mt-4 grid gap-3 md:grid-cols-3">
          {Object.entries(plan.employeeHours).map(([id,hours])=>{const e=employees.find(x=>x.id===id);return <div className="card" key={id}><p className="text-sm text-slate-500">{e?.firstName} {e?.lastName}</p><p className="text-2xl font-bold">{hours} h</p></div>})}
        </div>}
        {plan && plan.fulfilledPreferences && <div className="card mt-4">
          <h3 className="mb-3 font-bold">Toteutuneet työ- ja vuorotoiveet</h3>
          <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-4">
            {Object.entries(plan.fulfilledPreferences).map(([name, count]) =>
              <div key={name} className="rounded-lg bg-slate-50 p-3">
                <p className="text-sm text-slate-600">{name}</p>
                <p className="text-lg font-bold">{count} toivetta</p>
              </div>)}
          </div>
        </div>}
        <div className="mt-5 flex justify-end">
          <button onClick={async () => { if (await approve()) setStep(3) }} className="btn-primary"><CheckCircle2 size={17}/>Hyväksy suunnitelma</button>
        </div>
      </section>}

      {/* Vaihe 3: julkaisu tehdään erillisellä toiminnolla hyväksynnän jälkeen. */}
      {step===3&&<section className="card text-center py-12">
        <CheckCircle2 className="mx-auto text-emerald-600" size={44}/>
        <h2 className="mt-3 text-xl font-bold">Julkaisuvalmis</h2>
        <p className="mt-2 text-slate-500">Julkaise hyväksytty suunnitelma työntekijöille.</p>
        <button onClick={publish} className="btn-primary mt-5">Julkaise työvuorot</button>
      </section>}
    </main>
  )
}

export default App
