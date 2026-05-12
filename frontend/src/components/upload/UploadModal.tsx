import { useState, useCallback } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { useDropzone } from 'react-dropzone'
import { X, Upload, FileText, Music, Video, CheckCircle, AlertCircle, Loader } from 'lucide-react'
import { useAppStore } from '@/store/appStore'
import { documentsAPI } from '@/services/api'
import toast from 'react-hot-toast'
import { formatFileSize } from '@/utils/format'
import type { UploadProgress } from '@/types'

const ACCEPTED = {
  'application/pdf': ['.pdf'],
  'audio/*': ['.mp3', '.wav', '.ogg', '.m4a'],
  'video/*': ['.mp4', '.webm', '.mov', '.avi'],
}

const FileIcon = ({ type }: { type: string }) => {
  if (type.includes('pdf')) return <FileText size={18} className="text-red-400" />
  if (type.startsWith('audio')) return <Music size={18} className="text-purple-400" />
  if (type.startsWith('video')) return <Video size={18} className="text-blue-400" />
  return <FileText size={18} style={{ color: 'var(--text-muted)' }} />
}

export default function UploadModal() {
  const { setUploadModalOpen, addDocument } = useAppStore()
  const [queue, setQueue] = useState<UploadProgress[]>([])

  const onDrop = useCallback((accepted: File[]) => {
    accepted.forEach((file) => {
      const id = `${file.name}-${Date.now()}`
      setQueue((q) => [
        ...q,
        { fileId: id, filename: file.name, progress: 0, status: 'uploading' },
      ])

      documentsAPI.upload(file, (progress) => {
        setQueue((q) =>
          q.map((f) => (f.fileId === id ? { ...f, progress } : f))
        )
      })
        .then((doc) => {
          setQueue((q) =>
            q.map((f) => (f.fileId === id ? { ...f, status: 'done', progress: 100 } : f))
          )
          addDocument(doc)
          toast.success(`${file.name} uploaded! Processing...`)
        })
        .catch((err) => {
          setQueue((q) =>
            q.map((f) =>
              f.fileId === id ? { ...f, status: 'error', error: err.message } : f
            )
          )
        })
    })
  }, [addDocument])

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop,
    accept: ACCEPTED,
    maxSize: 524288000,
  })

  const allDone = queue.length > 0 && queue.every((f) => f.status === 'done' || f.status === 'error')

  return (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      style={{ background: 'rgba(0,0,0,0.7)', backdropFilter: 'blur(6px)' }}
      onClick={(e) => e.target === e.currentTarget && setUploadModalOpen(false)}
    >
      <motion.div
        initial={{ scale: 0.94, opacity: 0, y: 20 }}
        animate={{ scale: 1, opacity: 1, y: 0 }}
        exit={{ scale: 0.94, opacity: 0 }}
        transition={{ type: 'spring', damping: 25, stiffness: 300 }}
        className="w-full max-w-lg rounded-2xl overflow-hidden"
        style={{ background: 'var(--bg-card)', border: '1px solid var(--border)' }}
      >
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b" style={{ borderColor: 'var(--border)' }}>
          <div>
            <h2 className="font-semibold text-base" style={{ color: 'var(--text-primary)' }}>Upload Files</h2>
            <p className="text-xs mt-0.5" style={{ color: 'var(--text-muted)' }}>PDF, MP3, MP4, WAV, OGG · Max 500MB</p>
          </div>
          <button onClick={() => setUploadModalOpen(false)} className="btn-ghost p-2">
            <X size={16} />
          </button>
        </div>

        <div className="p-6 space-y-4">
          {/* Dropzone */}
          <div {...getRootProps()} className={`dropzone ${isDragActive ? 'active' : ''}`}>
            <input {...getInputProps()} />
            <motion.div
              animate={{ scale: isDragActive ? 1.05 : 1 }}
              className="flex flex-col items-center gap-3"
            >
              <div className="w-14 h-14 rounded-2xl flex items-center justify-center"
                style={{ background: isDragActive ? 'var(--accent-muted)' : 'var(--bg-hover)' }}>
                <Upload size={24} style={{ color: isDragActive ? 'var(--accent)' : 'var(--text-muted)' }} />
              </div>
              <div>
                <p className="font-medium text-sm" style={{ color: 'var(--text-primary)' }}>
                  {isDragActive ? 'Drop files here' : 'Drag & drop or click to browse'}
                </p>
                <p className="text-xs mt-1 text-center" style={{ color: 'var(--text-muted)' }}>
                  Supports PDF documents, audio files, and videos
                </p>
              </div>
            </motion.div>
          </div>

          {/* File Queue */}
          <AnimatePresence>
            {queue.length > 0 && (
              <motion.div
                initial={{ opacity: 0, height: 0 }}
                animate={{ opacity: 1, height: 'auto' }}
                className="space-y-2 max-h-60 overflow-y-auto"
              >
                {queue.map((file) => (
                  <motion.div
                    key={file.fileId}
                    initial={{ opacity: 0, x: -10 }}
                    animate={{ opacity: 1, x: 0 }}
                    className="flex items-center gap-3 p-3 rounded-xl"
                    style={{ background: 'var(--bg-hover)' }}
                  >
                    <FileIcon type={file.filename.split('.').pop() || ''} />
                    <div className="flex-1 min-w-0">
                      <p className="text-xs font-medium truncate" style={{ color: 'var(--text-primary)' }}>
                        {file.filename}
                      </p>
                      {file.status === 'uploading' && (
                        <div className="mt-1.5 progress-bar h-1">
                          <div className="progress-fill h-full" style={{ width: `${file.progress}%` }} />
                        </div>
                      )}
                      {file.status === 'error' && (
                        <p className="text-xs mt-0.5" style={{ color: 'var(--error)' }}>{file.error}</p>
                      )}
                    </div>
                    <div className="shrink-0">
                      {file.status === 'uploading' && <Loader size={14} className="animate-spin" style={{ color: 'var(--accent)' }} />}
                      {file.status === 'done' && <CheckCircle size={14} style={{ color: 'var(--success)' }} />}
                      {file.status === 'error' && <AlertCircle size={14} style={{ color: 'var(--error)' }} />}
                    </div>
                  </motion.div>
                ))}
              </motion.div>
            )}
          </AnimatePresence>

          {allDone && (
            <button onClick={() => setUploadModalOpen(false)} className="btn-primary w-full">
              Done
            </button>
          )}
        </div>
      </motion.div>
    </motion.div>
  )
}
