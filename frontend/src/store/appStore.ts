import { create } from 'zustand'

interface Document {
  id: string
  originalFilename: string
  contentType: string
  fileSize: number
  type: 'PDF' | 'AUDIO' | 'VIDEO' | 'TEXT'
  status: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED'
  summary?: string
  topics?: string[]
  duration?: number
  storageUrl?: string
  createdAt: string
}

interface Message {
  id: string
  role: 'user' | 'assistant'
  content: string
  sources?: Source[]
  timestamps?: TimestampRef[]
  createdAt: string
  isStreaming?: boolean
}

interface Source {
  documentId: string
  documentName?: string
  chunkId: string
  content: string
  relevanceScore: number
  pageNumber?: number
}

interface TimestampRef {
  documentId: string
  documentName?: string
  startTime: number
  endTime: number
  text: string
}

interface Conversation {
  id: string
  title: string
  documentIds: string[]
  messages: Message[]
  createdAt: string
  updatedAt: string
}

interface AppState {
  // Documents
  documents: Document[]
  selectedDocIds: string[]
  setDocuments: (docs: Document[]) => void
  addDocument: (doc: Document) => void
  updateDocument: (id: string, updates: Partial<Document>) => void
  removeDocument: (id: string) => void
  toggleDocSelection: (id: string) => void
  setSelectedDocIds: (ids: string[]) => void

  // Conversations
  conversations: Conversation[]
  activeConversationId: string | null
  messages: Message[]
  setConversations: (convs: Conversation[]) => void
  setActiveConversation: (id: string | null) => void
  setMessages: (msgs: Message[]) => void
  addMessage: (msg: Message) => void
  updateLastMessage: (content: string) => void
  finalizeMessage: (id: string, data: Partial<Message>) => void

  // Media player
  mediaDoc: Document | null
  playTimestamp: number | null
  setMediaDoc: (doc: Document | null) => void
  setPlayTimestamp: (t: number | null) => void

  // UI
  sidebarOpen: boolean
  uploadModalOpen: boolean
  setSidebarOpen: (open: boolean) => void
  setUploadModalOpen: (open: boolean) => void
}

export const useAppStore = create<AppState>((set, get) => ({
  documents: [],
  selectedDocIds: [],
  setDocuments: (docs) => set({ documents: docs }),
  addDocument: (doc) => set((s) => ({ documents: [doc, ...s.documents] })),
  updateDocument: (id, updates) =>
    set((s) => ({ documents: s.documents.map((d) => (d.id === id ? { ...d, ...updates } : d)) })),
  removeDocument: (id) =>
    set((s) => ({ documents: s.documents.filter((d) => d.id !== id) })),
  toggleDocSelection: (id) =>
    set((s) => ({
      selectedDocIds: s.selectedDocIds.includes(id)
        ? s.selectedDocIds.filter((x) => x !== id)
        : [...s.selectedDocIds, id],
    })),
  setSelectedDocIds: (ids) => set({ selectedDocIds: ids }),

  conversations: [],
  activeConversationId: null,
  messages: [],
  setConversations: (convs) => set({ conversations: convs }),
  setActiveConversation: (id) => set({ activeConversationId: id }),
  setMessages: (msgs) => set({ messages: msgs }),
  addMessage: (msg) => set((s) => ({ messages: [...s.messages, msg] })),
  updateLastMessage: (content) =>
    set((s) => {
      const msgs = [...s.messages]
      const last = msgs[msgs.length - 1]
      if (last && last.isStreaming) msgs[msgs.length - 1] = { ...last, content: last.content + content }
      return { messages: msgs }
    }),
  finalizeMessage: (id, data) =>
    set((s) => ({
      messages: s.messages.map((m) =>
        m.id === id ? { ...m, ...data, isStreaming: false } : m
      ),
    })),

  mediaDoc: null,
  playTimestamp: null,
  setMediaDoc: (doc) => set({ mediaDoc: doc }),
  setPlayTimestamp: (t) => set({ playTimestamp: t }),

  sidebarOpen: true,
  uploadModalOpen: false,
  setSidebarOpen: (open) => set({ sidebarOpen: open }),
  setUploadModalOpen: (open) => set({ uploadModalOpen: open }),
}))
