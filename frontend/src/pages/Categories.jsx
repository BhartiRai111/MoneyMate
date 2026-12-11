import { useCallback, useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import CategoryForm from '@/features/categories/CategoryForm'
import { categoryService } from '@/services/categoryService'
import { getErrorMessage } from '@/utils/errors'

const TABS = [
  { type: 'EXPENSE', label: 'Expense' },
  { type: 'INCOME', label: 'Income' },
]

export default function Categories() {
  const [type, setType] = useState('EXPENSE')
  const [categories, setCategories] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [editor, setEditor] = useState(null) // null = closed, {} = new, category = edit

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      setCategories(await categoryService.list({ type, includeArchived: true }))
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [type])

  useEffect(() => {
    load()
  }, [load])

  const act = (action) => async () => {
    setError('')
    try {
      await action()
      await load()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  const handleSaved = () => {
    setEditor(null)
    load()
  }

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-2xl font-semibold">Categories</h1>
        <p className="text-sm text-muted-foreground">Group your income and expenses. Used categories are archived, not deleted.</p>
      </div>

      <Card>
        <CardHeader>
          <div className="flex items-center justify-between gap-2">
            <div className="flex gap-2">
              {TABS.map((t) => (
                <Button key={t.type} size="sm" variant={type === t.type ? 'default' : 'outline'} onClick={() => { setType(t.type); setEditor(null) }}>
                  {t.label}
                </Button>
              ))}
            </div>
            <Button size="sm" onClick={() => setEditor({})}>
              Add category
            </Button>
          </div>
          <CardTitle className="sr-only">{type} categories</CardTitle>
          <CardDescription className="sr-only">List of your {type.toLowerCase()} categories</CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {error && <Alert variant="destructive">{error}</Alert>}

          {editor && (
            <CategoryForm
              key={editor.id ?? 'new'}
              category={editor.id ? editor : null}
              defaultType={type}
              onSaved={handleSaved}
              onCancel={() => setEditor(null)}
            />
          )}

          {loading ? (
            <Spinner />
          ) : categories.length === 0 ? (
            <p className="text-sm text-muted-foreground">No categories yet.</p>
          ) : (
            <ul className="divide-y overflow-hidden rounded-2xl border-2 bg-card">
              {categories.map((c) => (
                <li key={c.id} className="flex items-center justify-between gap-3 px-3 py-2">
                  <div className="flex items-center gap-3">
                    <span className="h-3 w-3 rounded-full" style={{ backgroundColor: c.color || '#9ca3af' }} />
                    <span className={c.isArchived ? 'text-muted-foreground line-through' : ''}>{c.name}</span>
                    {c.isArchived && <span className="text-xs text-muted-foreground">Archived</span>}
                  </div>
                  <div className="flex gap-2">
                    {c.isArchived ? (
                      <Button size="sm" variant="outline" onClick={act(() => categoryService.restore(c.id))}>
                        Restore
                      </Button>
                    ) : (
                      <>
                        <Button size="sm" variant="outline" onClick={() => setEditor(c)}>
                          Edit
                        </Button>
                        <Button size="sm" variant="outline" onClick={act(() => categoryService.remove(c.id))}>
                          Delete
                        </Button>
                      </>
                    )}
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
