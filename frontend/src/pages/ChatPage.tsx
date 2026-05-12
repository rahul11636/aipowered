import { useState, useRef, useEffect, useCallback } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { motion, AnimatePresence } from 'framer-motion'
import { Send, Plus, FileText, Music, Video, Paperclip, Sparkles, ChevronDown } from 'lucide-react'
import { useAppStore } from '@/store/appStore'
import { createChatStream, chatAPI } from '@/services/api'
import MessageBubble from '@/components/chat/MessageBubble'
import ConversationList from '@/components/chat/ConversationList'
import DocumentSelector from '@/components/chat/DocumentSelector'
import TypingIndicator from '@/components/chat/TypingIndicator'
import toast from 'react-hot-toast'
import type { Message } from '@/types'
import { v4 as uuidv4 } from 'uuid'

export default function ChatPage() {
  const { conversationId } = useParams()
  const navigate = useNavigate()
  const {
    messages, setMessages, addMessage, updateLastMessage, finalizeMessage,
    selectedDocIds, setActiveConversation, activeConversationId,
    setMediaDoc, setPlayTimestamp, documents
  } = useAppStore()

  const [input, setInput] = useState('')
  const [isStreaming, setIsStreaming] = useState(false)
  const [showDocs, setShowDocs] = useState(false)
  const [showScrollBtn, setShowScrollBtn] = useState(false)
  const messagesEndRef = useRef<HTMLDivElement>(null)
  const scrollContainerRef = useRef<HTMLDivElement>(null)
  const textareaRef = useRef<HTMLTextAreaElement>(null)
  const currentMsgId = useRef<string | null>(null)

  useEffect(() => {
    if (conversationId) {
      setActiveConversation(conversationId)
      chatAPI.getConversation(conversationId).then((conv) => {
        setMessages(conv.messages || [])
      }).catch(() => navigate('/chat'))
    } else {
      setMessages([])
      setActiveConversation(null)
    }
  }, [conversationId])

  const scrollToBottom = useCallback((smooth = true) => {
    messagesEndRef.current?.scrollIntoView({ behavior: smooth ? 'smooth' : 'auto' })
  }, [])

  useEffect(() => { scrollToBottom() }, [messages.length])

  const handleScroll = () => {
    const el = scrollContainerRef.current
    if (!el) return
    setShowScrollBtn(el.scrollHeight - el.scrollTop - el.clientHeight > 200)
  }

  const handleSend = async () => {
    const text = input.trim()
    if (!text || isStreaming) return

    setInput('')
    textareaRef.current!.style.height = 'auto'

    const userMsg: Message = {
      id: uuidv4(),
      role: 'user',
      content: text,
      createdAt: new Date().toISOString(),
    }
    addMessage(userMsg)

    const streamMsgId = uuidv4()
    currentMsgId.current = streamMsgId
    const streamMsg: Message = {
      id: streamMsgId,
      role: 'assistant',
      content: '',
      createdAt: new Date().toISOString(),
      isStreaming: true,
    }
    addMessage(streamMsg)
    setIsStreaming(true)

    createChatStream(
      {
        message: text,
        conversationId: activeConversationId || undefined,
        documentIds: selectedDocIds,
      },
      (chunk) => updateLastMessage(chunk),
      () => {
        setIsStreaming(false)
        finalizeMessage(streamMsgId, { isStreaming: false })
      },
      (err) => {
        setIsStreaming(false)
        finalizeMessage(streamMsgId, { content: 'Sorry, an error occurred. Please try again.', isStreaming: false })
        toast.error('Chat error: ' + err.message)
      }
    )
  }

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      handleSend()
    }
  }

  const handleTextareaChange = (e: React.ChangeEvent<HTMLTextAreaElement>) => {
    setInput(e.target.value)
    e.target.style.height = 'auto'
    e.target.style.height = Math.min(e.target.scrollHeight, 180) + 'px'
  }

  const handleTimestampClick = (docId: string, startTime: number) => {
    const doc = documents.find((d) => d.id === docId)
    if (doc) {
      setMediaDoc(doc as any)
      setPlayTimestamp(startTime)
    }
  }

  const isEmpty = messages.length === 0

  return (
    <div className="flex h-full" style={{ background: 'var(--bg-primary)' }}>
      {/* Conversation Sidebar */}
      <ConversationList />

      {/* Main Chat */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b shrink-0"
          style={{ borderColor: 'var(--border)', background: 'var(--bg-secondary)' }}>
          <div className="flex items-center gap-3">
            <button
              onClick={() => { navigate('/chat'); setMessages([]) }}
              className="btn-ghost flex items-center gap-2 text-xs"
            >
              <Plus size={14} />
              New Chat
            </button>
            {selectedDocIds.length > 0 && (
              <div className="badge badge-orange">
                {selectedDocIds.length} doc{selectedDocIds.length > 1 ? 's' : ''} selected
              </div>
            )}
          </div>
          <button
            onClick={() => setShowDocs(!showDocs)}
            className="btn-ghost flex items-center gap-2 text-xs"
          >
            <Paperclip size={13} />
            Attach Docs
          </button>
        </div>

        {/* Doc Selector Panel */}
        <AnimatePresence>
          {showDocs && (
            <motion.div
              initial={{ height: 0, opacity: 0 }}
              animate={{ height: 'auto', opacity: 1 }}
              exit={{ height: 0, opacity: 0 }}
              className="overflow-hidden border-b shrink-0"
              style={{ borderColor: 'var(--border)' }}
            >
              <DocumentSelector />
            </motion.div>
          )}
        </AnimatePresence>

        {/* Messages */}
        <div
          ref={scrollContainerRef}
          onScroll={handleScroll}
          className="flex-1 overflow-y-auto px-6 py-6 space-y-4"
        >
          {isEmpty ? (
            <EmptyState onSuggestion={(s) => { setInput(s); textareaRef.current?.focus() }} />
          ) : (
            <AnimatePresence initial={false}>
              {messages.map((msg) => (
                <MessageBubble
                  key={msg.id}
                  message={msg}
                  onTimestampClick={handleTimestampClick}
                />
              ))}
              {isStreaming && messages[messages.length - 1]?.isStreaming === false && (
                <TypingIndicator />
              )}
            </AnimatePresence>
          )}
          <div ref={messagesEndRef} />
        </div>

        {/* Scroll to bottom */}
        <AnimatePresence>
          {showScrollBtn && (
            <motion.button
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: 10 }}
              onClick={() => scrollToBottom()}
              className="absolute bottom-28 right-8 p-2 rounded-full shadow-lg"
              style={{ background: 'var(--bg-card)', border: '1px solid var(--border)' }}
            >
              <ChevronDown size={16} style={{ color: 'var(--text-secondary)' }} />
            </motion.button>
          )}
        </AnimatePresence>

        {/* Input */}
        <div className="px-6 pb-6 pt-3 shrink-0">
          <div className="relative rounded-2xl overflow-hidden"
            style={{ background: 'var(--bg-secondary)', border: '1px solid var(--border-hover)' }}>
            <textarea
              ref={textareaRef}
              value={input}
              onChange={handleTextareaChange}
              onKeyDown={handleKeyDown}
              placeholder="Ask anything about your documents..."
              disabled={isStreaming}
              rows={1}
              className="w-full bg-transparent px-5 py-4 pr-16 text-sm resize-none outline-none leading-relaxed"
              style={{ color: 'var(--text-primary)', maxHeight: '180px' }}
            />
            <button
              onClick={handleSend}
              disabled={!input.trim() || isStreaming}
              className="absolute right-3 bottom-3 p-2 rounded-xl transition-all duration-200 disabled:opacity-40"
              style={{ background: input.trim() && !isStreaming ? 'var(--accent)' : 'var(--bg-hover)' }}
            >
              {isStreaming
                ? <Sparkles size={15} className="animate-pulse text-white" />
                : <Send size={15} className="text-white" />
              }
            </button>
          </div>
          <p className="text-center text-xs mt-2" style={{ color: 'var(--text-muted)' }}>
            Press Enter to send · Shift+Enter for new line
          </p>
        </div>
      </div>
    </div>
  )
}

function EmptyState({ onSuggestion }: { onSuggestion: (s: string) => void }) {
  const suggestions = [
    'Summarize the key points from my document',
    'What are the main topics discussed?',
    'Extract all action items and deadlines',
    'Find timestamps where X is mentioned',
  ]
  return (
    <div className="flex flex-col items-center justify-center h-full py-20 gap-6">
      <motion.div
        initial={{ scale: 0.8, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        transition={{ type: 'spring', damping: 20 }}
        className="w-16 h-16 rounded-2xl flex items-center justify-center"
        style={{ background: 'var(--accent-muted)' }}
      >
        <Sparkles size={28} style={{ color: 'var(--accent)' }} />
      </motion.div>
      <div className="text-center">
        <h3 className="font-semibold text-lg" style={{ color: 'var(--text-primary)' }}>
          How can I help?
        </h3>
        <p className="text-sm mt-1" style={{ color: 'var(--text-muted)' }}>
          Ask questions about your uploaded documents
        </p>
      </div>
      <div className="grid grid-cols-2 gap-2 max-w-lg w-full">
        {suggestions.map((s) => (
          <motion.button
            key={s}
            whileHover={{ scale: 1.02 }}
            whileTap={{ scale: 0.98 }}
            onClick={() => onSuggestion(s)}
            className="p-3 rounded-xl text-left text-xs transition-colors"
            style={{ background: 'var(--bg-secondary)', border: '1px solid var(--border)', color: 'var(--text-secondary)' }}
          >
            {s}
          </motion.button>
        ))}
      </div>
    </div>
  )
}
