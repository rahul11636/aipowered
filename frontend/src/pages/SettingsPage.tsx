// SettingsPage.tsx
import { useState } from 'react'
import { motion } from 'framer-motion'
import { User, Key, Bell, Trash2, Save, Loader } from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import toast from 'react-hot-toast'

export default function SettingsPage() {
  const { user, updateUser } = useAuthStore()
  const [saving, setSaving] = useState(false)
  const [form, setForm] = useState({ fullName: user?.fullName || '', email: user?.email || '' })

  const save = async () => {
    setSaving(true)
    await new Promise(r => setTimeout(r, 800))
    updateUser({ fullName: form.fullName })
    toast.success('Settings saved')
    setSaving(false)
  }

  return (
    <div className="p-8 max-w-2xl mx-auto">
      <h1 className="text-xl font-bold mb-6" style={{ color: 'var(--text-primary)' }}>Settings</h1>

      <div className="space-y-4">
        {/* Profile */}
        <div className="card">
          <div className="flex items-center gap-2 mb-4">
            <User size={15} style={{ color: 'var(--accent)' }} />
            <h2 className="font-semibold text-sm" style={{ color: 'var(--text-primary)' }}>Profile</h2>
          </div>
          <div className="space-y-3">
            <div>
              <label className="block text-xs mb-1.5" style={{ color: 'var(--text-secondary)' }}>Full Name</label>
              <input className="input" value={form.fullName} onChange={e => setForm(f => ({ ...f, fullName: e.target.value }))} />
            </div>
            <div>
              <label className="block text-xs mb-1.5" style={{ color: 'var(--text-secondary)' }}>Email</label>
              <input className="input opacity-60" value={form.email} disabled />
            </div>
          </div>
          <button onClick={save} disabled={saving} className="btn-primary mt-4 flex items-center gap-2">
            {saving ? <Loader size={13} className="animate-spin" /> : <Save size={13} />}
            Save changes
          </button>
        </div>

        {/* API Keys info */}
        <div className="card">
          <div className="flex items-center gap-2 mb-4">
            <Key size={15} style={{ color: 'var(--accent)' }} />
            <h2 className="font-semibold text-sm" style={{ color: 'var(--text-primary)' }}>API Configuration</h2>
          </div>
          <p className="text-xs" style={{ color: 'var(--text-muted)' }}>
            Configure API keys in your environment variables (<code className="text-xs px-1 py-0.5 rounded" style={{ background: 'var(--bg-hover)' }}>GEMINI_API_KEY</code>, <code className="text-xs px-1 py-0.5 rounded" style={{ background: 'var(--bg-hover)' }}>OPENAI_API_KEY</code>).
          </p>
        </div>

        {/* Account */}
        <div className="card" style={{ borderColor: 'rgba(239,68,68,0.2)' }}>
          <div className="flex items-center gap-2 mb-4">
            <Trash2 size={15} style={{ color: 'var(--error)' }} />
            <h2 className="font-semibold text-sm" style={{ color: 'var(--text-primary)' }}>Danger Zone</h2>
          </div>
          <p className="text-xs mb-3" style={{ color: 'var(--text-muted)' }}>
            Permanently delete your account and all uploaded data.
          </p>
          <button className="px-4 py-2 rounded-xl text-xs font-medium transition-colors"
            style={{ background: 'rgba(239,68,68,0.1)', color: 'var(--error)', border: '1px solid rgba(239,68,68,0.2)' }}>
            Delete Account
          </button>
        </div>
      </div>
    </div>
  )
}
