import { Router, Request, Response } from 'express'
import { addVideoJob } from '../queue/videoQueue'
import { getVideoDocument } from '../services/firestore'
import { logger } from '../utils/logger'
import type { ProcessVideoRequest, ProcessVideoResponse } from '../types'

const router = Router()

router.post('/process', async (req: Request, res: Response) => {
  try {
    const { videoId, userId, rawVideoUrl } = req.body as ProcessVideoRequest

    if (!videoId || !userId || !rawVideoUrl) {
      res.status(400).json({
        error: 'Missing required fields: videoId, userId, rawVideoUrl',
      })
      return
    }

    const jobId = await addVideoJob({ videoId, userId, rawVideoUrl })

    const response: ProcessVideoResponse = {
      jobId,
      videoId,
      status: 'queued',
    }

    res.status(202).json(response)
  } catch (err) {
    logger.error({ err }, '[Routes] POST /videos/process failed')
    res.status(500).json({ error: 'Failed to queue video processing' })
  }
})

router.get('/:videoId', async (req: Request, res: Response) => {
  try {
    const videoId = req.params.videoId as string
    const doc = await getVideoDocument(videoId)

    if (!doc) {
      res.status(404).json({ error: 'Video not found' })
      return
    }

    res.json(doc)
  } catch (err) {
    logger.error({ err }, '[Routes] GET /videos/:id failed')
    res.status(500).json({ error: 'Failed to fetch video' })
  }
})

export default router
