import { useEffect, useState } from 'react'
import { NavLink, Outlet } from 'react-router-dom'
import {
  Bell, Target, Hash, LayoutDashboard, ArrowLeftRight, Tags, PiggyBank, Repeat, BarChart3, Settings, LogOut, Wallet,
} from 'lucide-react'
import { Button } from '@/components/ui/button'
import { useAuth } from '@/context/AuthContext'
import { ROUTES } from '@/constants/routes'
import { cn } from '@/lib/utils'
import { notificationService } from '@/services/notificationService'
import ThemeToggle from './ThemeToggle'

const NAV = [
  { to: ROUTES.DASHBOARD, label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: ROUTES.TRANSACTIONS, label: 'Transactions', icon: ArrowLeftRight },
  { to: ROUTES.CATEGORIES, label: 'Categories', icon: Tags },
  { to: ROUTES.BUDGETS, label: 'Budgets', icon: PiggyBank },
  { to: ROUTES.RECURRING, label: 'Recurring', icon: Repeat },
  { to: ROUTES.GOALS, label: 'Goals', icon: Target },
  { to: ROUTES.TAGS, label: 'Tags', icon: Hash },
  { to: ROUTES.REPORTS, label: 'Reports', icon: BarChart3 },
  { to: ROUTES.NOTIFICATIONS, label: 'Notifications', icon: Bell },
  { to: ROUTES.SETTINGS, label: 'Settings', icon: Settings },
]

const linkClass = ({ isActive }) =>
  cn(
    'flex items-center gap-3 rounded-full px-3 py-2 text-sm font-medium transition-colors',
    isActive ? 'bg-primary text-primary-foreground' : 'text-muted-foreground hover:bg-accent hover:text-foreground',
  )

export default function AppLayout() {
  const { user, signOut } = useAuth()
  const [unread, setUnread] = useState(0)

  // Bell badge: check on load and then every minute. Failing quietly is fine, the badge is only a hint.
  useEffect(() => {
    const check = () => notificationService.unreadCount().then(setUnread).catch(() => {})
    check()
    const timer = setInterval(check, 60000)
    return () => clearInterval(timer)
  }, [])

  return (
    <div className="min-h-screen md:grid md:grid-cols-[16rem_1fr]">
      {/* Sidebar (desktop) */}
      <aside className="hidden bg-sidebar md:flex md:flex-col">
        <div className="flex h-16 items-center gap-2 px-5 text-lg font-bold">
          <Wallet className="size-5" /> MoneyMate
        </div>
        <nav className="flex-1 space-y-1 px-3 pb-3">
          {NAV.map(({ to, label, icon: Icon, end }) => (
            <NavLink key={to} to={to} end={end} className={linkClass}>
              <Icon className="size-4" /> {label}
              {to === ROUTES.NOTIFICATIONS && unread > 0 && (
                <span className="ml-auto flex min-w-5 items-center justify-center rounded-full bg-destructive px-1.5 text-[10px] leading-5 text-white">
                  {unread > 9 ? '9+' : unread}
                </span>
              )}
            </NavLink>
          ))}
        </nav>
        <div className="flex items-center gap-2 border-t-2 p-3">
          <span className="min-w-0 flex-1 truncate px-2 text-sm font-medium">{user?.fullName}</span>
          <ThemeToggle />
          <Button variant="ghost" size="icon" onClick={signOut} title="Log out">
            <LogOut className="size-4" />
            <span className="sr-only">Log out</span>
          </Button>
        </div>
      </aside>

      <div className="flex min-w-0 flex-col">
        {/* Top bar (mobile only, the sidebar has all of this on desktop) */}
        <header className="flex h-14 items-center justify-between bg-sidebar px-4 md:hidden">
          <span className="font-semibold">MoneyMate</span>
          <div className="flex items-center gap-1">
            <Button asChild variant="ghost" size="icon">
              <NavLink to={ROUTES.SETTINGS} title="Settings">
                <Settings className="size-4" />
                <span className="sr-only">Settings</span>
              </NavLink>
            </Button>
            <Button asChild variant="ghost" size="icon" className="relative">
              <NavLink to={ROUTES.NOTIFICATIONS} title="Notifications">
                <Bell className="size-4" />
                {unread > 0 && (
                  <span className="absolute right-1 top-1 flex min-w-4 items-center justify-center rounded-full bg-destructive px-1 text-[10px] leading-4 text-white">
                    {unread > 9 ? '9+' : unread}
                  </span>
                )}
                <span className="sr-only">Notifications</span>
              </NavLink>
            </Button>
            <ThemeToggle />
            <Button variant="ghost" size="icon" onClick={signOut} title="Log out">
              <LogOut className="size-4" />
              <span className="sr-only">Log out</span>
            </Button>
          </div>
        </header>

        <main className="flex-1 p-4 pb-24 md:p-8 md:pb-8">
          <Outlet />
        </main>
      </div>

      {/* Bottom nav (mobile) */}
      <nav className="fixed inset-x-0 bottom-0 flex justify-around border-t-2 bg-card py-1 md:hidden">
        {NAV.slice(0, 5).map(({ to, label, icon: Icon, end }) => (
          <NavLink
            key={to}
            to={to}
            end={end}
            className={({ isActive }) =>
              cn('flex flex-col items-center gap-0.5 px-2 py-1 text-[10px]', isActive ? 'text-foreground font-semibold' : 'text-muted-foreground')
            }
          >
            <Icon className="size-5" /> {label}
          </NavLink>
        ))}
      </nav>
    </div>
  )
}
