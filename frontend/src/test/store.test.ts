import { describe, it, expect, beforeEach } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import { useAuthStore } from '@/store/authStore'
import { formatFileSize, formatTime, formatDate } from '@/utils/format'

// ── Auth Store Tests ──────────────────────────────────────
describe('AuthStore', () => {
  beforeEach(() => {
    useAuthStore.setState({
      user: null, token: null, refreshToken: null, isAuthenticated: false,
    })
  })

  it('setAuth updates state correctly', () => {
    const user = { id: '1', email: 'test@test.com', fullName: 'Test User', roles: ['USER'] }
    useAuthStore.getState().setAuth(user, 'access_token', 'refresh_token')
    const state = useAuthStore.getState()
    expect(state.isAuthenticated).toBe(true)
    expect(state.token).toBe('access_token')
    expect(state.user?.email).toBe('test@test.com')
  })

  it('logout clears state', () => {
    const user = { id: '1', email: 'test@test.com', fullName: 'Test', roles: ['USER'] }
    useAuthStore.getState().setAuth(user, 'token', 'refresh')
    useAuthStore.getState().logout()
    const state = useAuthStore.getState()
    expect(state.isAuthenticated).toBe(false)
    expect(state.token).toBeNull()
    expect(state.user).toBeNull()
  })

  it('updateUser merges user data', () => {
    const user = { id: '1', email: 'test@test.com', fullName: 'Old Name', roles: ['USER'] }
    useAuthStore.getState().setAuth(user, 'token', 'refresh')
    useAuthStore.getState().updateUser({ fullName: 'New Name' })
    expect(useAuthStore.getState().user?.fullName).toBe('New Name')
    expect(useAuthStore.getState().user?.email).toBe('test@test.com')
  })

  it('setTokens updates tokens without user change', () => {
    const user = { id: '1', email: 'test@test.com', fullName: 'Test', roles: ['USER'] }
    useAuthStore.getState().setAuth(user, 'old_token', 'old_refresh')
    useAuthStore.getState().setTokens('new_token', 'new_refresh')
    expect(useAuthStore.getState().token).toBe('new_token')
    expect(useAuthStore.getState().user?.email).toBe('test@test.com')
  })
})

// ── Format Utils Tests ──────────────────────────────────
describe('formatFileSize', () => {
  it('formats bytes correctly', () => {
    expect(formatFileSize(0)).toBe('0 B')
    expect(formatFileSize(512)).toBe('512 B')
    expect(formatFileSize(1024)).toBe('1 KB')
    expect(formatFileSize(1536)).toBe('1.5 KB')
    expect(formatFileSize(1048576)).toBe('1 MB')
    expect(formatFileSize(5242880)).toBe('5 MB')
    expect(formatFileSize(1073741824)).toBe('1 GB')
  })
})

describe('formatTime', () => {
  it('formats seconds as MM:SS', () => {
    expect(formatTime(0)).toBe('0:00')
    expect(formatTime(30)).toBe('0:30')
    expect(formatTime(60)).toBe('1:00')
    expect(formatTime(90)).toBe('1:30')
    expect(formatTime(125)).toBe('2:05')
  })

  it('formats hours as H:MM:SS', () => {
    expect(formatTime(3600)).toBe('1:00:00')
    expect(formatTime(3661)).toBe('1:01:01')
  })

  it('handles invalid values', () => {
    expect(formatTime(NaN)).toBe('0:00')
    expect(formatTime(0)).toBe('0:00')
  })
})

describe('formatDate', () => {
  it('returns "just now" for very recent dates', () => {
    const now = new Date().toISOString()
    expect(formatDate(now)).toBe('just now')
  })

  it('returns minutes for recent dates', () => {
    const fiveMinAgo = new Date(Date.now() - 5 * 60 * 1000).toISOString()
    expect(formatDate(fiveMinAgo)).toBe('5m ago')
  })

  it('returns hours for older dates', () => {
    const twoHoursAgo = new Date(Date.now() - 2 * 60 * 60 * 1000).toISOString()
    expect(formatDate(twoHoursAgo)).toBe('2h ago')
  })
})
