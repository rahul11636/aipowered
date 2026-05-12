import { useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { FileText, MessageSquare, Upload, Zap, TrendingUp, Clock, Music, Video } from 'lucide-react'
import { useAppStore } from '@/store/appStore'
import { useAuthStore } from '@/store/authStore'
import { documentsAPI } from '@/services/api'
import { formatFileSize, formatDate } from '@/utils/format'

const stagger = {
  container: { hidden: {}, show: { transition: { staggerChildren: 0.07 } } },
  item: { hidden: { opacity: 0, y: 16 }, show: { opacity: 1, y: 0 } },
}

export default function DashboardPage() {
  const { user } = useAuthStore()
  const { documents, setDocuments, setUploadModalOpen } = useAppStore()
  const navigate = useNavigate()

  useEffect(() => {
    documentsAPI.getAll().then((data) => setDocuments(data.content || []))
  }, [])

  const stats = {
    total: documents.length,
    pdfs: documents.filter((d: any) => d.type === 'PDF').length,
    audio: documents.filter((d: any) => d.type === 'AUDIO').length,
    video: documents.filter((d: any) => d.type === 'VIDEO').length,
    completed: documents.filter((d: any) => d.status === 'COMPLETED').length,
    processing: documents.filter((d: any) => d.status === 'PROCESSING' || d.status === 'PENDING').length,
  }

  const recent = [...documents].sort((a: any, b: any) =>
    new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
  ).slice(0, 5)

  const hour = new Date().getHours()
  const greeting = hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening'

  return (
    <div className="p-8 max-w-5xl mx-auto">
      {/* Header */}
      <motion.div
        initial={{ opacity: 0, y: -10 }}
        animate={{ opacity: 1, y: 0 }}
        className="mb-8"
      >
        <h1 className="text-2xl font-bold" style={{ color: 'var(--text-primary)' }}>
          {greeting}, {user?.fullName?.split(' ')[0]} 👋
        </h1>
        <p className="text-sm mt-1" style={{ color: 'var(--text-muted)' }}>
          Here's an overview of your DocuAI workspace
        </p>
      </motion.div>

      {/* Stats Grid */}
      <motion.div
        variants={stagger.container}
        initial="hidden"
        animate="show"
        className="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-8"
      >
        {[
          { label: 'Total Files', value: stats.total, icon: FileText, color: '#f97316' },
          { label: 'PDFs', value: stats.pdfs, icon: FileText, color: '#ef4444' },
          { label: 'Audio Files', value: stats.audio, icon: Music, color: '#a855f7' },
          { label: 'Videos', value: stats.video, icon: Video, color: '#3b82f6' },
        ].map(({ label, value, icon: Icon, color }) => (
          <motion.div key={label} variants={stagger.item} className="card">
            <div className="flex items-center justify-between mb-3">
              <div className="w-9 h-9 rounded-xl flex items-center justify-center"
                style={{ background: color + '20' }}>
                <Icon size={16} style={{ color }} />
              </div>
              <TrendingUp size={12} style={{ color: 'var(--success)' }} />
            </div>
            <p className="text-2xl font-bold" style={{ color: 'var(--text-primary)' }}>{value}</p>
            <p className="text-xs mt-0.5" style={{ color: 'var(--text-muted)' }}>{label}</p>
          </motion.div>
        ))}
      </motion.div>

      {/* Quick Actions */}
      <motion.div
        initial={{ opacity: 0, y: 10 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.2 }}
        className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-8"
      >
        <button
          onClick={() => setUploadModalOpen(true)}
          className="card text-left hover:border-orange-500/40 transition-colors group"
          style={{ borderColor: 'var(--border)' }}
        >
          <div className="w-10 h-10 rounded-xl flex items-center justify-center mb-3"
            style={{ background: 'var(--accent-muted)' }}>
            <Upload size={18} style={{ color: 'var(--accent)' }} />
          </div>
          <h3 className="font-semibold text-sm" style={{ color: 'var(--text-primary)' }}>Upload Files</h3>
          <p className="text-xs mt-1" style={{ color: 'var(--text-muted)' }}>
            PDF, audio, video · Max 500MB
          </p>
        </button>

        <button
          onClick={() => navigate('/chat')}
          className="card text-left hover:border-orange-500/40 transition-colors group"
        >
          <div className="w-10 h-10 rounded-xl flex items-center justify-center mb-3"
            style={{ background: 'rgba(99,102,241,0.15)' }}>
            <MessageSquare size={18} className="text-indigo-400" />
          </div>
          <h3 className="font-semibold text-sm" style={{ color: 'var(--text-primary)' }}>Start Chat</h3>
          <p className="text-xs mt-1" style={{ color: 'var(--text-muted)' }}>
            Ask AI about your documents
          </p>
        </button>

        <button
          onClick={() => navigate('/documents')}
          className="card text-left hover:border-orange-500/40 transition-colors"
        >
          <div className="w-10 h-10 rounded-xl flex items-center justify-center mb-3"
            style={{ background: 'rgba(34,197,94,0.15)' }}>
            <Zap size={18} className="text-green-400" />
          </div>
          <h3 className="font-semibold text-sm" style={{ color: 'var(--text-primary)' }}>View Library</h3>
          <p className="text-xs mt-1" style={{ color: 'var(--text-muted)' }}>
            Browse and manage files
          </p>
        </button>
      </motion.div>

      {/* Recent Documents */}
      <motion.div
        initial={{ opacity: 0, y: 10 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.3 }}
        className="card"
      >
        <div className="flex items-center justify-between mb-4">
          <h2 className="font-semibold text-sm" style={{ color: 'var(--text-primary)' }}>
            Recent Files
          </h2>
          <button onClick={() => navigate('/documents')} className="text-xs" style={{ color: 'var(--accent)' }}>
            View all
          </button>
        </div>

        {recent.length === 0 ? (
          <div className="text-center py-8">
            <Upload size={28} className="mx-auto mb-2" style={{ color: 'var(--text-muted)' }} />
            <p className="text-sm" style={{ color: 'var(--text-muted)' }}>No files yet. Upload your first document!</p>
          </div>
        ) : (
          <div className="space-y-2">
            {recent.map((doc: any) => (
              <div key={doc.id} className="flex items-center gap-3 p-2.5 rounded-xl transition-colors hover:bg-[var(--bg-hover)]">
                <div className="w-8 h-8 rounded-lg flex items-center justify-center shrink-0"
                  style={{ background: 'var(--bg-hover)' }}>
                  {doc.type === 'PDF' && <FileText size={14} className="text-red-400" />}
                  {doc.type === 'AUDIO' && <Music size={14} className="text-purple-400" />}
                  {doc.type === 'VIDEO' && <Video size={14} className="text-blue-400" />}
                </div>
                <div className="flex-1 min-w-0">
                  <p className="text-xs font-medium truncate" style={{ color: 'var(--text-primary)' }}>
                    {doc.originalFilename}
                  </p>
                  <p className="text-xs" style={{ color: 'var(--text-muted)' }}>
                    {formatFileSize(doc.fileSize)} · {formatDate(doc.createdAt)}
                  </p>
                </div>
                <span className={`badge ${
                  doc.status === 'COMPLETED' ? 'badge-green' :
                  doc.status === 'FAILED' ? 'badge-red' : 'badge-yellow'
                }`}>
                  {doc.status.toLowerCase()}
                </span>
              </div>
            ))}
          </div>
        )}
      </motion.div>
    </div>
  )
}
