import ProfileForm from '@/features/settings/ProfileForm'
import ChangePasswordForm from '@/features/settings/ChangePasswordForm'
import SessionsList from '@/features/settings/SessionsList'

export default function Settings() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold">Settings</h1>
        <p className="text-sm text-muted-foreground">Your profile and security.</p>
      </div>
      <div className="grid items-start gap-6 lg:grid-cols-2">
        <ProfileForm />
        <div className="space-y-6">
          <ChangePasswordForm />
          <SessionsList />
        </div>
      </div>
    </div>
  )
}
