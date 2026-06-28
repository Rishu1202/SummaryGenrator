import React, { useState } from 'react'

export default function SectionCard({ title, children, onRegenerate, editableContent, onSaveEdit }) {
  const [isEditing, setIsEditing] = useState(false)
  const [draft, setDraft] = useState(editableContent || '')

  const handleSave = () => {
    onSaveEdit && onSaveEdit(draft)
    setIsEditing(false)
  }

  return (
    <div className="card">
      <div className="card-header">
        <h3>{title}</h3>
        <div className="actions">
          {onRegenerate && <button onClick={onRegenerate}>Regenerate</button>}
          {onSaveEdit && (
            isEditing ? (
              <>
                <button className="secondary" onClick={() => setIsEditing(false)}>Cancel</button>
                <button onClick={handleSave}>Save</button>
              </>
            ) : (
              <button className="secondary" onClick={() => setIsEditing(true)}>Edit</button>
            )
          )}
        </div>
      </div>
      <div className="card-body">
        {isEditing ? (
          <textarea value={draft} onChange={(e) => setDraft(e.target.value)} rows={8} />
        ) : (
          children
        )}
      </div>
    </div>
  )
}
