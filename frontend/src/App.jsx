import React, { useEffect, useState } from 'react'
import { createMeeting, listMeetings, regenerateSection, updateSummary } from './api'
import SectionCard from './components/SectionCard'

export default function App() {
  const [title, setTitle] = useState('')
  const [content, setContent] = useState('')
  const [meetingDate, setMeetingDate] = useState('')
  const [usePast, setUsePast] = useState(true)
  const [current, setCurrent] = useState(null)
  const [meetings, setMeetings] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    refreshList()
  }, [])

  async function refreshList() {
    try {
      const data = await listMeetings()
      setMeetings(data)
      if (!current && data.length > 0) {
        setCurrent(data[data.length - 1])
      }
    } catch (e) {
      console.error(e)
      setError('Failed to load meetings')
    }
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setLoading(true)
    setError('')
    try {
      const payload = { title, content, meetingDate: meetingDate || undefined, usePast }
      const res = await createMeeting(payload)
      setCurrent(res)
      await refreshList()
      setTitle('')
      setContent('')
      setMeetingDate('')
    } catch (e2) {
      console.error(e2)
      setError(e2.message || 'Failed to create/summarize meeting')
    } finally {
      setLoading(false)
    }
  }

  async function handleRegenerate(section) {
    if (!current) return
    setLoading(true)
    setError('')
    try {
      const res = await regenerateSection(current.id, section)
      const updated = { ...current, summary: res }
      setCurrent(updated)
      await refreshList()
    } catch (e) {
      console.error(e)
      setError('Failed to regenerate section')
    } finally {
      setLoading(false)
    }
  }

  async function handleSaveSection(sectionKey, editedText) {
    if (!current) return
    try {
      // Convert textarea text back to arrays appropriately
      let payload = {}
      if (sectionKey === 'agenda') {
        payload.agenda = editedText.split('\n').map(s => s.trim()).filter(Boolean)
      } else if (sectionKey === 'keyDecisions') {
        payload.keyDecisions = editedText.split('\n').map(s => s.trim()).filter(Boolean)
      } else if (sectionKey === 'actionItems') {
        // Expect one per line as "owner | task | due"
        const lines = editedText.split('\n').map(s => s.trim()).filter(Boolean)
        payload.actionItems = lines.map(line => {
          const parts = line.split('|').map(p => p.trim())
          return { owner: parts[0] || 'Unknown', task: parts[1] || '', dueDate: parts[2] || 'Unknown' }
        })
      }
      const res = await updateSummary(current.id, payload)
      const updated = { ...current, summary: res }
      setCurrent(updated)
      await refreshList()
    } catch (e) {
      console.error(e)
      setError('Failed to save changes')
    }
  }

  function renderAgenda() {
    const lines = (current?.summary?.agenda || []).map((a, i) => <li key={i}>{a}</li>)
    const editable = (current?.summary?.agenda || []).join('\n')
    return (
      <SectionCard
        title="Agenda"
        onRegenerate={() => handleRegenerate('agenda')}
        editableContent={editable}
        onSaveEdit={(txt) => handleSaveSection('agenda', txt)}
      >
        <ul>{lines}</ul>
      </SectionCard>
    )
  }

  function renderKeyDecisions() {
    const lines = (current?.summary?.keyDecisions || []).map((d, i) => <li key={i}>{d}</li>)
    const editable = (current?.summary?.keyDecisions || []).join('\n')
    return (
      <SectionCard
        title="Key Decisions"
        onRegenerate={() => handleRegenerate('keyDecisions')}
        editableContent={editable}
        onSaveEdit={(txt) => handleSaveSection('keyDecisions', txt)}
      >
        <ul>{lines}</ul>
      </SectionCard>
    )
  }

  function renderActionItems() {
    const items = (current?.summary?.actionItems || [])
    const lines = items.map((ai, i) => (
      <li key={i}>
        <strong>{ai.owner || 'Unknown'}</strong>: {ai.task} {ai.dueDate ? `(Due: ${ai.dueDate})` : ''}
      </li>
    ))
    const editable = items.map(ai => `${ai.owner || 'Unknown'} | ${ai.task || ''} | ${ai.dueDate || 'Unknown'}`).join('\n')
    return (
      <SectionCard
        title="Action Items"
        onRegenerate={() => handleRegenerate('actionItems')}
        editableContent={editable}
        onSaveEdit={(txt) => handleSaveSection('actionItems', txt)}
      >
        <ul>{lines}</ul>
      </SectionCard>
    )
  }

  return (
    <div className="container">
      <header>
        <h1>Smart Meeting Summary Generator</h1>
        <p>Enter a meeting transcript to extract agenda, decisions, and action items using the Cursor API.</p>
      </header>

      <main>
        <section className="form-section">
          <form onSubmit={handleSubmit}>
            <div className="row">
              <label>Title</label>
              <input value={title} onChange={e => setTitle(e.target.value)} placeholder="Sprint Planning - Week 26" required />
            </div>
            <div className="row">
              <label>Meeting Date</label>
              <input type="datetime-local" value={meetingDate} onChange={e => setMeetingDate(e.target.value)} />
            </div>
            <div className="row">
              <label>Transcript</label>
              <textarea value={content} onChange={e => setContent(e.target.value)} rows={10} placeholder="Paste or type your meeting notes..." required />
            </div>
            <div className="row inline">
              <label>
                <input type="checkbox" checked={usePast} onChange={e => setUsePast(e.target.checked)} />
                Use recent meetings for context (RAG)
              </label>
            </div>
            <div className="row">
              <button type="submit" disabled={loading}>{loading ? 'Generating...' : 'Create & Summarize'}</button>
            </div>
            {error && <div className="error">{error}</div>}
          </form>
        </section>

        {current && (
          <section className="summary-section">
            <h2>Summary for: {current.title}</h2>
            <div className="grid">
              {renderAgenda()}
              {renderKeyDecisions()}
              {renderActionItems()}
            </div>
          </section>
        )}

        <section className="history-section">
          <h2>Past Meetings</h2>
          <div className="list">
            {meetings.map(m => (
              <div
                key={m.id}
                className={`list-item ${current?.id === m.id ? 'active' : ''}`}
                onClick={() => setCurrent(m)}
                title="Select to view"
              >
                <div className="title">{m.title}</div>
                <div className="date">{m.meetingDate || m.createdAt}</div>
              </div>
            ))}
          </div>
        </section>
      </main>

      <footer>
        <small>Backend: http://localhost:8080 · Frontend: http://localhost:5173</small>
      </footer>
    </div>
  )
}
