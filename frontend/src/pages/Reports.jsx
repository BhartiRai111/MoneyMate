import { useState } from 'react'
import { Button } from '@/components/ui/button'
import ExportCsv from '@/features/reports/ExportCsv'
import MonthlyReport from '@/features/reports/MonthlyReport'
import YearlyReport from '@/features/reports/YearlyReport'

const TABS = [
  { id: 'monthly', label: 'Monthly' },
  { id: 'yearly', label: 'Yearly' },
  { id: 'export', label: 'Export' },
]

export default function Reports() {
  const [tab, setTab] = useState('monthly')

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-2xl font-semibold">Reports</h1>
        <p className="text-sm text-muted-foreground">Where your money came from and where it went.</p>
      </div>
      <div className="flex gap-2">
        {TABS.map((t) => (
          <Button key={t.id} size="sm" variant={tab === t.id ? 'default' : 'outline'} onClick={() => setTab(t.id)}>
            {t.label}
          </Button>
        ))}
      </div>
      {tab === 'monthly' && <MonthlyReport />}
      {tab === 'yearly' && <YearlyReport />}
      {tab === 'export' && <ExportCsv />}
    </div>
  )
}
