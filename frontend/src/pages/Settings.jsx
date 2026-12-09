import ProfileForm from '@/features/settings/ProfileForm'
import ChangePasswordForm from '@/features/settings/ChangePasswordForm'
import SessionsList from '@/features/settings/SessionsList'

export default function Settings() {
  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <h1 className="text-2xl font-semibold">Settings</h1>
      <ProfileForm />
      <ChangePasswordForm />
      <SessionsList />
    </div>
  )
}
