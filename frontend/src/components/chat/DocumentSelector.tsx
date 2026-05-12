// DocumentSelector.tsx
import { FileText, Music, Video, Check } from 'lucide-react'
import { useAppStore } from '@/store/appStore'
import { useEffect } from 'react'
import { documentsAPI } from '@/services/api'

const TypeIcon = ({ type }: { type: string }) => {
  if (type === 'PDF') return <FileText size={13} className="text-red-400" />
  if (type === 'AUDIO') return <Music size={13} className="text-purple-400" />
  return <Video size={13} className="text-blue-400" />
}

export default function DocumentSelector() {
  const { documents, setDocuments, selectedDocIds, toggleDocSelection } = useAppStore()

  useEffect(() => {
    if (documents.length === 0) {
      documentsAPI.getAll().then((data) => setDocuments(data.content || []))
    }
  }, [])

  const completed = documents.filter((d: any) => d.status === 'COMPLETED')

  return (
    <div className="px-6 py-3">
      <p className="text-xs font-medium mb-2" style={{ color: 'var(--text-muted)' }}>
        Select documents to query ({selectedDocIds.length} selected)
      </p>
      <div className="flex flex-wrap gap-2">
        {completed.length === 0 ? (
          <p className="text-xs" style={{ color: 'var(--text-muted)' }}>No processed documents available. Upload and process files first.</p>
        ) : (
          completed.map((doc: any) => {
            const selected = selectedDocIds.includes(doc.id)
            return (
              <button
                key={doc.id}
                onClick={() => toggleDocSelection(doc.id)}
                className="flex items-center gap-2 px-3 py-1.5 rounded-lg text-xs transition-all"
                style={{
                  background: selected ? 'var(--accent-muted)' : 'var(--bg-hover)',
                  border: `1px solid ${selected ? 'var(--accent)' : 'var(--border)'}`,
                  color: selected ? 'var(--accent)' : 'var(--text-secondary)',
                }}
              >
                <TypeIcon type={doc.type} />
                <span className="max-w-[120px] truncate">{doc.originalFilename}</span>
                {selected && <Check size={11} />}
              </button>
            )
          })
        )}
      </div>
    </div>
  )
}
