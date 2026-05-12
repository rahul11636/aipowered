export type DocumentType = 'PDF' | 'AUDIO' | 'VIDEO' | 'TEXT'
export type ProcessingStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED'
export type MessageRole = 'user' | 'assistant' | 'system'

export interface Document {
  id: string
  filename: string
  originalFilename: string
  contentType: string
  fileSize: number
  storageUrl: string
  type: DocumentType
  status: ProcessingStatus
  summary?: string
  topics?: string[]
  keyPoints?: string[]
  pageCount?: number
  duration?: number
  language?: string
  embeddingCount?: number
  errorMessage?: string
  createdAt: string
  updatedAt: string
}

export interface Source {
  documentId: string
  documentName?: string
  chunkId: string
  content: string
  relevanceScore: number
  pageNumber?: number
}

export interface TimestampRef {
  documentId: string
  documentName?: string
  startTime: number
  endTime: number
  text: string
}

export interface Message {
  id: string
  role: MessageRole
  content: string
  sources?: Source[]
  timestamps?: TimestampRef[]
  tokenCount?: number
  createdAt: string
  isStreaming?: boolean
}

export interface Conversation {
  id: string
  userId: string
  title: string
  documentIds: string[]
  messages: Message[]
  archived: boolean
  createdAt: string
  updatedAt: string
}

export interface User {
  id: string
  email: string
  fullName: string
  avatarUrl?: string
  roles: string[]
  createdAt?: string
}

export interface PaginatedResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
}

export interface ApiResponse<T> {
  success: boolean
  message?: string
  data: T
  errorCode?: string
}

export interface UploadProgress {
  fileId: string
  filename: string
  progress: number
  status: 'uploading' | 'processing' | 'done' | 'error'
  error?: string
}
