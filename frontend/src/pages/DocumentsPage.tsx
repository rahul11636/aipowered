import { useEffect, useState } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { FileText, Music, Video, Trash2, MessageSquare, Sparkles, Search, Filter, RefreshCw, Play } from 'lucide-react'
import { useAppStore } from '@/store/appStore'
import { documentsAPI } from '@/services/api'
import { formatFileSize, formatDate, formatTime } from '@/utils/format'
import { useNavigate } from 'react-router-dom'
import toast from 'react-hot-toast'

const TypeIcon = ({ type }: { type: string }) => {
  if (type === 'PDF') return <FileText size={16} className="text-red-400" />
  if (type === 'AUDIO') return <Music size={16} className="text-purple-400" />
  return <Video size={16} className="text-blue-400" />
}

export default function DocumentsPage() {
  const { documents, setDocuments, removeDocument, setMediaDoc, setUploadModalOpen } = useAppStore()
  const [search, setSearch] = useState('')
  const [filter, setFilter] = useState('ALL')
  const [summaryDocId, setSummaryDocId] = useState<string | null>(null)
  const [summary, setSummary] = useState<Record<string, string>>({})
  const [loadingSummary, setLoadingSummary] = useState<string | null>(null)
  const navigate = useNavigate()

  useEffect(() => {
    documentsAPI.getAll().then((data) => setDocuments(data.content || []))
  }, [])

  const filtered = documents.filter((d: any) => {
    const matchSearch = d.originalFilename.toLowerCase().includes(search.toLowerCase())
    const matchFilter = filter === 'ALL' || d.type === filter
    return matchSearch && matchFilter
  })

  const handleDelete = async (id: string) => {
    if (!confirm('Delete this document and its embeddings?')) return
    await documentsAPI.delete(id)
    removeDocument(id)
    toast.success('Document deleted')
  }

  const handleSummarize = async (id: string) => {
    if (summary[id]) { setSummaryDocId(summaryDocId === id ? null : id); return }
    setLoadingSummary(id)
    try {
      const data = await documentsAPI.summarize(id)
      setSummary((s) => ({ ...s, [id]: data.summary }))
      setSummaryDocId(id)
    } finally { setLoadingSummary(null) }
  }

  return (
    <div className="p-8 max-w-5xl mx-auto">
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-xl font-bold" style={{ color: 'var(--text-primary)' }}>Document Library</h1>
          <p className="text-xs mt-0.5" style={{ color: 'var(--text-muted)' }}>
            {documents.length} files · {documents.filter((d: any) => d.status === 'COMPLETED').length} processed
          </p>
        </div>
        <button onClick={() => setUploadModalOpen(true)} className="btn-primary flex items-center gap-2">
          <FileText size={14} />
          Upload
        </button>
      </div>

      {/* Filters */}
      <div className="flex items-center gap-3 mb-6">
        <div className="relative flex-1 max-w-xs">
          <Search size={13} className="absolute left-3 top-1/2 -translate-y-1/2" style={{ color: 'var(--text-muted)' }} />
          <input
            className="input pl-8 h-9 text-xs"
            placeholder="Search files..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <div className="flex gap-1.5">
          {['ALL', 'PDF', 'AUDIO', 'VIDEO'].map((f) => (
            <button
              key={f}
              onClick={() => setFilter(f)}
              className="px-3 py-1.5 rounded-lg text-xs font-medium transition-colors"
              style={{
                background: filter === f ? 'var(--accent-muted)' : 'var(--bg-secondary)',
                color: filter === f ? 'var(--accent)' : 'var(--text-muted)',
                border: `1px solid ${filter === f ? 'var(--accent)' : 'var(--border)'}`,
              }}
            >
              {f}
            </button>
          ))}
        </div>
      </div>

      {/* Document Grid */}
      {filtered.length === 0 ? (
        <div className="text-center py-20">
          <FileText size={36} className="mx-auto mb-3" style={{ color: 'var(--text-muted)' }} />
          <p style={{ color: 'var(--text-muted)' }}>No documents found</p>
        </div>
      ) : (
        <motion.div
          layout
          className="grid grid-cols-1 md:grid-cols-2 gap-4"
        >
          <AnimatePresence>
            {filtered.map((doc: any) => (
              <motion.div
                key={doc.id}
                layout
                initial={{ opacity: 0, scale: 0.97 }}
                animate={{ opacity: 1, scale: 1 }}
                exit={{ opacity: 0, scale: 0.95 }}
                className="card group"
              >
                <div className="flex items-start gap-3">
                  <div className="w-10 h-10 rounded-xl flex items-center justify-center shrink-0"
                    style={{ background: 'var(--bg-hover)' }}>
                    <TypeIcon type={doc.type} />
                  </div>
                  <div className="flex-1 min-w-0">
                    <p className="text-sm font-medium truncate" style={{ color: 'var(--text-primary)' }}>
                      {doc.originalFilename}
                    </p>
                    <div className="flex items-center gap-2 mt-0.5">
                      <span className="text-xs" style={{ color: 'var(--text-muted)' }}>
                        {formatFileSize(doc.fileSize)}
                      </span>
                      <span style={{ color: 'var(--border)' }}>·</span>
                      <span className="text-xs" style={{ color: 'var(--text-muted)' }}>
                        {formatDate(doc.createdAt)}
                      </span>
                      {doc.duration && (
                        <>
                          <span style={{ color: 'var(--border)' }}>·</span>
                          <span className="text-xs" style={{ color: 'var(--text-muted)' }}>
                            {formatTime(doc.duration)}
                          </span>
                        </>
                      )}
                    </div>
                  </div>
                  <span className={`badge shrink-0 ${
                    doc.status === 'COMPLETED' ? 'badge-green' :
                    doc.status === 'FAILED' ? 'badge-red' :
                    doc.status === 'PROCESSING' ? 'badge-yellow' : 'badge-yellow'
                  }`}>
                    {doc.status === 'PROCESSING' || doc.status === 'PENDING'
                      ? <span className="flex items-center gap-1"><RefreshCw size={10} className="animate-spin" /> {doc.status.toLowerCase()}</span>
                      : doc.status.toLowerCase()
                    }
                  </span>
                </div>

                {/* Topics */}
                {doc.topics && doc.topics.length > 0 && (
                  <div className="flex flex-wrap gap-1 mt-3">
                    {doc.topics.slice(0, 4).map((t: string) => (
                      <span key={t} className="badge badge-orange text-xs">{t}</span>
                    ))}
                  </div>
                )}

                {/* Summary */}
                <AnimatePresence>
                  {summaryDocId === doc.id && summary[doc.id] && (
                    <motion.div
                      initial={{ height: 0, opacity: 0 }}
                      animate={{ height: 'auto', opacity: 1 }}
                      exit={{ height: 0, opacity: 0 }}
                      className="mt-3 overflow-hidden"
                    >
                      <p className="text-xs p-3 rounded-xl leading-relaxed"
                        style={{ background: 'var(--bg-hover)', color: 'var(--text-secondary)' }}>
                        {summary[doc.id]}
                      </p>
                    </motion.div>
                  )}
                </AnimatePresence>

                {/* Actions */}
                <div className="flex items-center gap-2 mt-3 pt-3 border-t" style={{ borderColor: 'var(--border)' }}>
                  <button
                    onClick={() => { navigate('/chat'); setTimeout(() => {}, 100) }}
                    className="flex items-center gap-1.5 text-xs px-3 py-1.5 rounded-lg transition-colors"
                    style={{ background: 'var(--accent-muted)', color: 'var(--accent)' }}
                  >
                    <MessageSquare size={11} />
                    Chat
                  </button>
                  {(doc.type === 'AUDIO' || doc.type === 'VIDEO') && (
                    <button
                      onClick={() => setMediaDoc(doc)}
                      className="flex items-center gap-1.5 text-xs px-3 py-1.5 rounded-lg transition-colors"
                      style={{ background: 'rgba(99,102,241,0.15)', color: '#818cf8' }}
                    >
                      <Play size={11} />
                      Play
                    </button>
                  )}
                  <button
                    onClick={() => handleSummarize(doc.id)}
                    disabled={doc.status !== 'COMPLETED' || loadingSummary === doc.id}
                    className="flex items-center gap-1.5 text-xs px-3 py-1.5 rounded-lg transition-colors disabled:opacity-40"
                    style={{ background: 'rgba(34,197,94,0.15)', color: '#22c55e' }}
                  >
                    <Sparkles size={11} className={loadingSummary === doc.id ? 'animate-spin' : ''} />
                    {summaryDocId === doc.id ? 'Hide' : 'Summary'}
                  </button>
                  <button
                    onClick={() => handleDelete(doc.id)}
                    className="ml-auto flex items-center gap-1.5 text-xs px-2.5 py-1.5 rounded-lg transition-colors"
                    style={{ color: 'var(--error)' }}
                  >
                    <Trash2 size={11} />
                  </button>
                </div>
              </motion.div>
            ))}
          </AnimatePresence>
        </motion.div>
      )}
    </div>
  )
}
