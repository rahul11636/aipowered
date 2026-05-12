import { Outlet } from 'react-router-dom'
import { AnimatePresence, motion } from 'framer-motion'
import Sidebar from './Sidebar'
import { useAppStore } from '@/store/appStore'
import UploadModal from '@/components/upload/UploadModal'
import MediaPlayer from '@/components/media/MediaPlayer'

export default function AppLayout() {
  const { sidebarOpen, uploadModalOpen, mediaDoc } = useAppStore()

  return (
    <div className="flex h-screen overflow-hidden" style={{ background: 'var(--bg-primary)' }}>
      <Sidebar />
      <main
        className="flex-1 overflow-y-auto transition-all duration-300"
        style={{ marginLeft: sidebarOpen ? 0 : 0 }}
      >
        <AnimatePresence mode="wait">
          <motion.div
            key={location.pathname}
            initial={{ opacity: 0, y: 8 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.2 }}
            className="h-full"
          >
            <Outlet />
          </motion.div>
        </AnimatePresence>
      </main>

      <AnimatePresence>
        {uploadModalOpen && <UploadModal />}
      </AnimatePresence>

      {mediaDoc && (
        <div className="fixed bottom-0 left-0 right-0 z-50">
          <MediaPlayer />
        </div>
      )}
    </div>
  )
}
