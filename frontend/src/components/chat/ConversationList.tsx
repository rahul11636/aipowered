// ConversationList.tsx
import { useEffect } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { motion } from 'framer-motion'
import { MessageSquare, Trash2 } from 'lucide-react'
import { useAppStore } from '@/store/appStore'
import { chatAPI } from '@/services/api'
import toast from 'react-hot-toast'

export default function ConversationList() {
  const { conversationId } = useParams()
  const { conversations, setConversations } = useAppStore()
  const navigate = useNavigate()

  useEffect(() => {
    chatAPI.getConversations().then((data) => setConversations(data.content || []))
  }, [])

  const handleDelete = async (id: string, e: React.MouseEvent) => {
    e.stopPropagation()
    await chatAPI.deleteConversation(id)
    setConversations(conversations.filter((c: any) => c.id !== id))
    if (conversationId === id) navigate('/chat')
    toast.success('Conversation deleted')
  }

  return (
    <div className="w-52 border-r flex flex-col shrink-0 h-full overflow-hidden"
      style={{ borderColor: 'var(--border)', background: 'var(--bg-secondary)' }}>
      <div className="px-4 py-3 border-b" style={{ borderColor: 'var(--border)' }}>
        <p className="text-xs font-semibold uppercase tracking-wider" style={{ color: 'var(--text-muted)' }}>
          History
        </p>
      </div>
      <div className="flex-1 overflow-y-auto py-2 px-2">
        {conversations.length === 0 ? (
          <p className="text-xs text-center py-6" style={{ color: 'var(--text-muted)' }}>No conversations yet</p>
        ) : (
          conversations.map((conv: any) => (
            <motion.div
              key={conv.id}
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              onClick={() => navigate(`/chat/${conv.id}`)}
              className={`group flex items-center gap-2 px-2.5 py-2 rounded-lg cursor-pointer transition-colors mb-0.5 ${
                conversationId === conv.id ? 'active' : ''
              } sidebar-item`}
            >
              <MessageSquare size={13} className="shrink-0" />
              <span className="flex-1 text-xs truncate">{conv.title}</span>
              <button
                onClick={(e) => handleDelete(conv.id, e)}
                className="opacity-0 group-hover:opacity-100 transition-opacity p-0.5 rounded"
              >
                <Trash2 size={11} style={{ color: 'var(--error)' }} />
              </button>
            </motion.div>
          ))
        )}
      </div>
    </div>
  )
}
