import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import MessageBubble from '@/components/chat/MessageBubble'
import TypingIndicator from '@/components/chat/TypingIndicator'
import type { Message } from '@/types'

const userMessage: Message = {
  id: 'msg-1',
  role: 'user',
  content: 'Hello, what is this document about?',
  createdAt: new Date().toISOString(),
}

const assistantMessage: Message = {
  id: 'msg-2',
  role: 'assistant',
  content: '## Overview\nThis document covers **machine learning** fundamentals.',
  sources: [
    {
      documentId: 'doc-1',
      documentName: 'ml-guide.pdf',
      chunkId: 'chunk-1',
      content: 'Machine learning is a subset of AI...',
      relevanceScore: 0.92,
      pageNumber: 3,
    },
  ],
  timestamps: [
    {
      documentId: 'doc-2',
      documentName: 'lecture.mp4',
      startTime: 125.5,
      endTime: 145.2,
      text: 'Introduction to neural networks',
    },
  ],
  createdAt: new Date().toISOString(),
}

const streamingMessage: Message = {
  id: 'msg-3',
  role: 'assistant',
  content: '',
  isStreaming: true,
  createdAt: new Date().toISOString(),
}

describe('MessageBubble', () => {
  it('renders user message correctly', () => {
    render(<MessageBubble message={userMessage} />)
    expect(screen.getByText(userMessage.content)).toBeInTheDocument()
  })

  it('renders assistant message with markdown', () => {
    render(<MessageBubble message={assistantMessage} />)
    expect(screen.getByText(/machine learning/i)).toBeInTheDocument()
  })

  it('shows sources when present', () => {
    render(<MessageBubble message={assistantMessage} />)
    expect(screen.getByText(/ml-guide.pdf/i)).toBeInTheDocument()
    expect(screen.getByText(/p\.3/i)).toBeInTheDocument()
  })

  it('shows timestamp references when present', () => {
    render(<MessageBubble message={assistantMessage} />)
    expect(screen.getByText(/Introduction to neural networks/i)).toBeInTheDocument()
    expect(screen.getByText(/2:05/)).toBeInTheDocument()
  })

  it('calls onTimestampClick when timestamp clicked', () => {
    const onTimestampClick = vi.fn()
    render(<MessageBubble message={assistantMessage} onTimestampClick={onTimestampClick} />)
    const tsButton = screen.getByText(/Introduction to neural networks/i).closest('button')
    fireEvent.click(tsButton!)
    expect(onTimestampClick).toHaveBeenCalledWith('doc-2', 125.5)
  })

  it('shows typing animation for streaming empty message', () => {
    const { container } = render(<MessageBubble message={streamingMessage} />)
    const dots = container.querySelectorAll('.typing-dot')
    expect(dots.length).toBe(3)
  })

  it('applies correct styling for user vs assistant', () => {
    const { rerender, container } = render(<MessageBubble message={userMessage} />)
    const userBubble = container.querySelector('[style*="var(--accent)"]')
    expect(userBubble).toBeTruthy()
  })
})

describe('TypingIndicator', () => {
  it('renders three typing dots', () => {
    const { container } = render(<TypingIndicator />)
    const dots = container.querySelectorAll('.typing-dot')
    expect(dots.length).toBe(3)
  })

  it('renders with sparkles icon', () => {
    const { container } = render(<TypingIndicator />)
    expect(container.querySelector('svg')).toBeTruthy()
  })
})
