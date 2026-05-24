import { db } from '../config/firebase'
import { logger } from '../utils/logger'
import type { VideoDocument, VideoStatus } from '../types'

const COLLECTION = 'videos'

export async function updateVideoStatus(
  videoId: string,
  status: VideoStatus,
  progress: number,
  extraFields?: Partial<VideoDocument>
): Promise<void> {
  if (!db) {
    logger.warn({ videoId, status, progress }, '[Firestore] Skipping update — no db connection')
    return
  }

  try {
    const data: Record<string, unknown> = {
      videoId,
      status,
      progress,
      updatedAt: new Date(),
      ...extraFields,
    }

    if (!extraFields?.createdAt) {
      data.createdAt = new Date()
    }

    await db.collection(COLLECTION).doc(videoId).set(data, { merge: true })
    logger.info({ videoId, status, progress }, '[Firestore] Document updated')
  } catch (err) {
    logger.error({ videoId, err }, '[Firestore] Update failed')
  }
}

export async function getVideoDocument(videoId: string): Promise<VideoDocument | null> {
  if (!db) return null

  try {
    const doc = await db.collection(COLLECTION).doc(videoId).get()
    if (!doc.exists) return null
    return doc.data() as VideoDocument
  } catch (err) {
    logger.error({ videoId, err }, '[Firestore] Get document failed')
    return null
  }
}
