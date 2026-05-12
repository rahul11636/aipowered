// LandingPage.tsx
import { motion } from 'framer-motion'
import { Link } from 'react-router-dom'
import { Zap, FileText, Music, Video, MessageSquare, ArrowRight, Shield, Cpu, Globe } from 'lucide-react'

export default function LandingPage() {
  return (
    <div className="min-h-screen" style={{ background: 'var(--bg-primary)' }}>
      {/* Nav */}
      <nav className="flex items-center justify-between px-8 py-5 border-b" style={{ borderColor: 'var(--border)' }}>
        <div className="flex items-center gap-2">
          <div className="w-8 h-8 rounded-xl flex items-center justify-center" style={{ background: 'var(--accent)' }}>
            <Zap size={16} className="text-white" />
          </div>
          <span className="font-bold text-lg" style={{ color: 'var(--text-primary)' }}>DocuAI</span>
        </div>
        <div className="flex items-center gap-3">
          <Link to="/auth" className="btn-ghost text-sm">Sign in</Link>
          <Link to="/auth" className="btn-primary text-sm">Get started free</Link>
        </div>
      </nav>

      {/* Hero */}
      <section className="text-center px-8 py-24 max-w-3xl mx-auto">
        <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }}>
          <span className="badge badge-orange mb-6 inline-block">Powered by Gemini AI</span>
          <h1 className="text-5xl font-bold leading-tight mb-6" style={{ color: 'var(--text-primary)' }}>
            Your documents,<br /><span className="gradient-text">finally intelligent</span>
          </h1>
          <p className="text-lg leading-relaxed mb-10" style={{ color: 'var(--text-secondary)' }}>
            Upload PDFs, audio, and video. Ask questions in plain English.
            Get accurate answers with source citations and timestamp navigation.
          </p>
          <div className="flex items-center justify-center gap-4">
            <Link to="/auth" className="btn-primary flex items-center gap-2 px-6 py-3 text-sm">
              Start for free <ArrowRight size={15} />
            </Link>
          </div>
        </motion.div>
      </section>

      {/* Features */}
      <section className="px-8 pb-24 max-w-5xl mx-auto">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          {[
            { icon: FileText, title: 'PDF Intelligence', desc: 'Extract text, generate embeddings, semantic search across all pages.', color: '#ef4444' },
            { icon: Music, title: 'Audio Transcription', desc: 'Whisper-powered transcription with precise timestamps for every segment.', color: '#a855f7' },
            { icon: Video, title: 'Video Analysis', desc: 'Full video transcription — jump to exact moments from chat answers.', color: '#3b82f6' },
            { icon: MessageSquare, title: 'RAG-Powered Chat', desc: 'Context-aware answers with source citations. Never hallucinates.', color: '#f97316' },
            { icon: Shield, title: 'JWT Auth & Security', desc: 'Secure user accounts with refresh tokens and role-based access.', color: '#22c55e' },
            { icon: Cpu, title: 'Vector Search', desc: 'FAISS-based semantic similarity search across all your documents.', color: '#eab308' },
          ].map(({ icon: Icon, title, desc, color }) => (
            <motion.div
              key={title}
              initial={{ opacity: 0, y: 20 }}
              whileInView={{ opacity: 1, y: 0 }}
              viewport={{ once: true }}
              className="card"
            >
              <div className="w-10 h-10 rounded-xl flex items-center justify-center mb-4"
                style={{ background: color + '20' }}>
                <Icon size={18} style={{ color }} />
              </div>
              <h3 className="font-semibold text-sm mb-1.5" style={{ color: 'var(--text-primary)' }}>{title}</h3>
              <p className="text-xs leading-relaxed" style={{ color: 'var(--text-muted)' }}>{desc}</p>
            </motion.div>
          ))}
        </div>
      </section>

      {/* Footer */}
      <footer className="border-t px-8 py-6 text-center" style={{ borderColor: 'var(--border)' }}>
        <p className="text-xs" style={{ color: 'var(--text-muted)' }}>
          © 2025 DocuAI · Built with Spring Boot, React, Gemini AI
        </p>
      </footer>
    </div>
  )
}
