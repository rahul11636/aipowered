import { useState, useRef, useEffect } from 'react'
import { motion } from 'framer-motion'
import { Play, Pause, Volume2, VolumeX, X, SkipBack, SkipForward, Maximize2 } from 'lucide-react'
import { useAppStore } from '@/store/appStore'
import { formatTime } from '@/utils/format'

export default function MediaPlayer() {
  const { mediaDoc, playTimestamp, setMediaDoc, setPlayTimestamp } = useAppStore()
  const mediaRef = useRef<HTMLVideoElement | HTMLAudioElement>(null)
  const [playing, setPlaying] = useState(false)
  const [currentTime, setCurrentTime] = useState(0)
  const [duration, setDuration] = useState(0)
  const [volume, setVolume] = useState(1)
  const [muted, setMuted] = useState(false)

  const isVideo = mediaDoc?.type === 'VIDEO'
  const src = mediaDoc?.storageUrl

  useEffect(() => {
    if (playTimestamp !== null && mediaRef.current) {
      mediaRef.current.currentTime = playTimestamp
      mediaRef.current.play()
      setPlaying(true)
      setPlayTimestamp(null)
    }
  }, [playTimestamp])

  const togglePlay = () => {
    if (!mediaRef.current) return
    if (playing) { mediaRef.current.pause(); setPlaying(false) }
    else { mediaRef.current.play(); setPlaying(true) }
  }

  const handleSeek = (e: React.ChangeEvent<HTMLInputElement>) => {
    const t = Number(e.target.value)
    if (mediaRef.current) mediaRef.current.currentTime = t
    setCurrentTime(t)
  }

  const skip = (delta: number) => {
    if (mediaRef.current) {
      mediaRef.current.currentTime = Math.max(0, Math.min(duration, currentTime + delta))
    }
  }

  if (!mediaDoc) return null

  return (
    <motion.div
      initial={{ y: 100, opacity: 0 }}
      animate={{ y: 0, opacity: 1 }}
      exit={{ y: 100, opacity: 0 }}
      className="border-t px-6 py-4 flex items-center gap-6"
      style={{ background: 'var(--bg-secondary)', borderColor: 'var(--border)' }}
    >
      {/* Hidden media element */}
      {isVideo ? (
        <video
          ref={mediaRef as React.RefObject<HTMLVideoElement>}
          src={src}
          className="hidden"
          onTimeUpdate={() => setCurrentTime(mediaRef.current?.currentTime || 0)}
          onDurationChange={() => setDuration(mediaRef.current?.duration || 0)}
          onEnded={() => setPlaying(false)}
          muted={muted}
        />
      ) : (
        <audio
          ref={mediaRef as React.RefObject<HTMLAudioElement>}
          src={src}
          onTimeUpdate={() => setCurrentTime(mediaRef.current?.currentTime || 0)}
          onDurationChange={() => setDuration(mediaRef.current?.duration || 0)}
          onEnded={() => setPlaying(false)}
          muted={muted}
        />
      )}

      {/* File info */}
      <div className="min-w-0 w-48 shrink-0">
        <p className="text-xs font-medium truncate" style={{ color: 'var(--text-primary)' }}>
          {mediaDoc.originalFilename}
        </p>
        <p className="text-xs" style={{ color: 'var(--text-muted)' }}>
          {mediaDoc.type}
        </p>
      </div>

      {/* Controls */}
      <div className="flex items-center gap-4">
        <button onClick={() => skip(-10)} className="btn-ghost p-1.5">
          <SkipBack size={16} />
        </button>
        <button onClick={togglePlay} className="w-9 h-9 rounded-full flex items-center justify-center transition-transform active:scale-95"
          style={{ background: 'var(--accent)' }}>
          {playing ? <Pause size={16} className="text-white" /> : <Play size={16} className="text-white ml-0.5" />}
        </button>
        <button onClick={() => skip(10)} className="btn-ghost p-1.5">
          <SkipForward size={16} />
        </button>
      </div>

      {/* Progress */}
      <div className="flex-1 flex items-center gap-3">
        <span className="text-xs w-10 text-right shrink-0" style={{ color: 'var(--text-muted)' }}>
          {formatTime(currentTime)}
        </span>
        <div className="relative flex-1 h-1.5 rounded-full" style={{ background: 'var(--bg-hover)' }}>
          <div
            className="absolute left-0 top-0 h-full rounded-full transition-all"
            style={{ width: `${duration ? (currentTime / duration) * 100 : 0}%`, background: 'var(--accent)' }}
          />
          <input
            type="range"
            min={0}
            max={duration || 100}
            value={currentTime}
            onChange={handleSeek}
            className="absolute inset-0 w-full opacity-0 cursor-pointer h-full"
          />
        </div>
        <span className="text-xs w-10 shrink-0" style={{ color: 'var(--text-muted)' }}>
          {formatTime(duration)}
        </span>
      </div>

      {/* Volume */}
      <div className="flex items-center gap-2 shrink-0">
        <button onClick={() => setMuted(!muted)} className="btn-ghost p-1.5">
          {muted ? <VolumeX size={14} /> : <Volume2 size={14} />}
        </button>
        <input
          type="range" min={0} max={1} step={0.05} value={muted ? 0 : volume}
          onChange={(e) => {
            const v = Number(e.target.value)
            setVolume(v)
            if (mediaRef.current) mediaRef.current.volume = v
            setMuted(v === 0)
          }}
          className="w-16 accent-orange-500"
        />
      </div>

      {/* Close */}
      <button onClick={() => setMediaDoc(null)} className="btn-ghost p-1.5">
        <X size={16} />
      </button>
    </motion.div>
  )
}
