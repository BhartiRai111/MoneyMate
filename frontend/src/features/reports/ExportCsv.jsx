import { useState } from 'react'
import Spinner from '@/components/common/Spinner'
import FormField from '@/components/forms/FormField'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { reportService } from '@/services/reportService'
import { getErrorMessage } from '@/utils/errors'

const today = () => new Date().toLocaleDateString('en-CA')
const startOfYear = () => `${new Date().getFullYear()}-01-01`

/** Axios turns a failed blob response into a Blob, so the JSON error has to be read out of it. */
async function readError(err) {
  const blob = err?.response?.data
  if (blob instanceof Blob) {
    try {
      const body = JSON.parse(await blob.text())
      return body.message || getErrorMessage(err)
    } catch {
      return getErrorMessage(err)
    }
  }
  return getErrorMessage(err)
}

export default function ExportCsv() {
  const [range, setRange] = useState({ from: startOfYear(), to: today() })
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const set = (field) => (e) => setRange((r) => ({ ...r, [field]: e.target.value }))

  const handleExport = async () => {
    setBusy(true)
    setError('')
    try {
      const blob = await reportService.exportCsv(range.from, range.to)
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `moneymate-${range.from}-to-${range.to}.csv`
      link.click()
      URL.revokeObjectURL(url)
    } catch (err) {
      setError(await readError(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Export transactions</CardTitle>
        <CardDescription>CSV file with every transaction in its original currency (nothing is converted). Up to 5 years at a time.</CardDescription>
      </CardHeader>
      <CardContent className="max-w-md space-y-4">
        {error && <Alert variant="destructive">{error}</Alert>}
        <div className="grid grid-cols-2 gap-3">
          <FormField id="exFrom" label="From">
            <Input id="exFrom" type="date" value={range.from} onChange={set('from')} />
          </FormField>
          <FormField id="exTo" label="To">
            <Input id="exTo" type="date" value={range.to} onChange={set('to')} />
          </FormField>
        </div>
        <Button onClick={handleExport} disabled={busy || !range.from || !range.to}>
          {busy && <Spinner />} Download CSV
        </Button>
      </CardContent>
    </Card>
  )
}
