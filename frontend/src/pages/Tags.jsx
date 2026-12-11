import { Hash } from 'lucide-react'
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

      {loading ? (
        <Spinner />
      ) : tags.length === 0 ? (
        <Card>
          <CardContent>
            <p className="text-sm text-muted-foreground">No tags yet.</p>
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {tags.map((t) => (
            <Card key={t.id}>
              <CardContent className="flex items-center gap-3">
                <span className="flex size-10 shrink-0 items-center justify-center rounded-xl" style={{ backgroundColor: `${t.color || '#9ca3af'}33` }}>
                  <Hash className="size-4" style={{ color: t.color || '#9ca3af' }} />
                </span>
                <div className="min-w-0 flex-1">
                  <p className="truncate font-medium">{t.name}</p>
                  <p className="text-xs text-muted-foreground">{t.usageCount} transaction(s)</p>
                </div>
                <div className="flex gap-2">
                  <Button size="sm" variant="outline" onClick={() => setEditor(t)}>
                    Edit
                  </Button>
                  <Button size="sm" variant="outline" onClick={() => handleDelete(t)}>
                    Delete
                  </Button>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  )
}
