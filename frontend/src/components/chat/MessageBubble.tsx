import { motion } from 'framer-motion'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import { Prism as SyntaxHighlighter } from 'react-syntax-highlighter'
import { oneDark } from 'react-syntax-highlighter/dist/esm/styles/prism'
import { Clock, FileText, ExternalLink, User, Sparkles } from 'lucide-react'
import type { Message } from '@/types'
import { formatTime } from '@/utils/format'

interface Props {
  message: Message
  onTimestampClick?: (docId: string, startTime: number) => void
}

export default function MessageBubble({ message, onTimestampClick }: Props) {
  const isUser = message.role === 'user'

  return (
    <motion.div
      initial={{ opacity: 0, y: 10 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.2 }}
      className={`flex gap-3 ${isUser ? 'flex-row-reverse' : 'flex-row'}`}
    >
      {/* Avatar */}
      <div className={`w-8 h-8 rounded-xl shrink-0 flex items-center justify-center ${
        isUser ? 'mt-1' : 'mt-1'
      }`}
        style={{ background: isUser ? 'var(--accent)' : 'var(--bg-hover)' }}
      >
        {isUser
          ? <User size={14} className="text-white" />
          : <Sparkles size={14} style={{ color: 'var(--accent)' }} />
        }
      </div>

      <div className={`flex flex-col gap-1.5 max-w-[78%] ${isUser ? 'items-end' : 'items-start'}`}>
        {/* Content */}
        <div
          className={`rounded-2xl px-4 py-3 text-sm leading-relaxed ${
            isUser ? 'rounded-tr-sm' : 'rounded-tl-sm'
          }`}
          style={isUser
            ? { background: 'var(--accent)', color: 'white' }
            : { background: 'var(--bg-secondary)', border: '1px solid var(--border)', color: 'var(--text-primary)' }
          }
        >
          {message.isStreaming && message.content === '' ? (
            <TypingDots />
          ) : isUser ? (
            <p className="whitespace-pre-wrap">{message.content}</p>
          ) : (
            <div className="prose-dark">
              <ReactMarkdown
                remarkPlugins={[remarkGfm]}
                components={{
                  code({ node, className, children, ...props }: any) {
                    const match = /language-(\w+)/.exec(className || '')
                    const isBlock = !props.inline
                    return isBlock ? (
                      <SyntaxHighlighter
                        style={oneDark}
                        language={match?.[1] || 'text'}
                        PreTag="div"
                        customStyle={{ borderRadius: '10px', fontSize: '12px', margin: '8px 0' }}
                      >
                        {String(children).replace(/\n$/, '')}
                      </SyntaxHighlighter>
                    ) : (
                      <code
                        className="px-1.5 py-0.5 rounded text-xs font-mono"
                        style={{ background: 'var(--bg-hover)' }}
                        {...props}
                      >
                        {children}
                      </code>
                    )
                  },
                }}
              >
                {message.content}
              </ReactMarkdown>
              {message.isStreaming && <span className="inline-block w-0.5 h-4 ml-0.5 bg-current animate-pulse" />}
            </div>
          )}
        </div>

        {/* Sources */}
        {!isUser && message.sources && message.sources.length > 0 && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            className="flex flex-col gap-1.5 w-full"
          >
            <p className="text-xs font-medium px-1" style={{ color: 'var(--text-muted)' }}>Sources</p>
            <div className="flex flex-wrap gap-1.5">
              {message.sources.slice(0, 3).map((src) => (
                <div
                  key={src.chunkId}
                  className="flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg text-xs"
                  style={{ background: 'var(--bg-hover)', border: '1px solid var(--border)', color: 'var(--text-secondary)' }}
                >
                  <FileText size={11} />
                  <span className="max-w-[140px] truncate">
                    {src.documentName || 'Document'}
                    {src.pageNumber ? ` · p.${src.pageNumber}` : ''}
                  </span>
                  <span className="text-xs" style={{ color: 'var(--accent)' }}>
                    {Math.round(src.relevanceScore * 100)}%
                  </span>
                </div>
              ))}
            </div>
          </motion.div>
        )}

        {/* Timestamps */}
        {!isUser && message.timestamps && message.timestamps.length > 0 && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            className="flex flex-col gap-1.5 w-full"
          >
            <p className="text-xs font-medium px-1" style={{ color: 'var(--text-muted)' }}>Jump to</p>
            <div className="flex flex-col gap-1">
              {message.timestamps.map((ts, i) => (
                <button
                  key={i}
                  onClick={() => onTimestampClick?.(ts.documentId, ts.startTime)}
                  className="flex items-center gap-2 px-3 py-2 rounded-xl text-xs text-left transition-colors group"
                  style={{ background: 'var(--accent-muted)', border: '1px solid rgba(249,115,22,0.2)' }}
                >
                  <Clock size={11} style={{ color: 'var(--accent)' }} />
                  <span style={{ color: 'var(--accent)', fontWeight: 500 }}>
                    {formatTime(ts.startTime)} – {formatTime(ts.endTime)}
                  </span>
                  <span className="flex-1 truncate" style={{ color: 'var(--text-secondary)' }}>
                    {ts.text}
                  </span>
                  <ExternalLink size={11} className="opacity-0 group-hover:opacity-100 transition-opacity"
                    style={{ color: 'var(--accent)' }} />
                </button>
              ))}
            </div>
          </motion.div>
        )}

        {/* Timestamp */}
        <p className="text-xs px-1" style={{ color: 'var(--text-muted)' }}>
          {new Date(message.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
        </p>
      </div>
    </motion.div>
  )
}

function TypingDots() {
  return (
    <div className="flex items-center gap-1 py-1">
      {[0, 1, 2].map((i) => (
        <div
          key={i}
          className="typing-dot"
          style={{ animationDelay: `${i * 0.15}s` }}
        />
      ))}
    </div>
  )
}
