import { useCallback, useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import TagForm from '@/features/tags/TagForm'
import { tagService } from '@/services/tagService'
import { getErrorMessage } from '@/utils/errors'

export default function Tags() {
  const [tags, setTags] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [editor, setEditor] = useState(null) // null = closed, {} = new, tag = edit

  const load = useCallback(async () => {
    setError('')
    try {
      setTags(await tagService.list())
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const handleSaved = () => {
    setEditor(null)
    load()
  }

  const handleDelete = async (tag) => {
    if (!window.confirm(`Delete the tag "${tag.name}"? It is removed from ${tag.usageCount} transaction(s); the transactions stay.`)) return
    setError('')
    try {
      await tagService.remove(tag.id)
      await load()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  return (
    <div className="space-y-4">
      <div className="flex items-start justify-between gap-2">
        <div>
          <h1 className="text-2xl font-semibold">Tags</h1>
          <p className="text-sm text-muted-foreground">Label transactions across categories, for example a trip or a project.</p>
        </div>
        <Button onClick={() => setEditor({})}>Add tag</Button>
      </div>

      {editor && <TagForm key={editor.id ?? 'new'} tag={editor.id ? editor : null} onSaved={handleSaved} onCancel={() => setEditor(null)} />}
      {error && <Alert variant="destructive">{error}</Alert>}

      <Card>
        <CardContent>
          {loading ? (
            <Spinner />
          ) : tags.length === 0 ? (
            <p className="text-sm text-muted-foreground">No tags yet.</p>
          ) : (
            <ul className="divide-y overflow-hidden rounded-2xl border-2 bg-card">
              {tags.map((t) => (
                <li key={t.id} className="flex items-center justify-between gap-3 px-3 py-2">
                  <div className="flex items-center gap-3">
                    <span className="h-3 w-3 rounded-full" style={{ backgroundColor: t.color || '#9ca3af' }} />
                    <span className="text-sm">{t.name}</span>
                    <span className="text-xs text-muted-foreground">{t.usageCount} transaction(s)</span>
                  </div>
                  <div className="flex gap-2">
                    <Button size="sm" variant="outline" onClick={() => setEditor(t)}>
                      Edit
                    </Button>
                    <Button size="sm" variant="outline" onClick={() => handleDelete(t)}>
                      Delete
                    </Button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
