import { Worker } from 'bullmq'
import { redisConnection } from '../config/redis'
import { updateVideoStatus } from '../services/firestore'
import { downloadVideo } from '../services/downloader'
import { transcodeToHls } from '../services/transcoder'
import { extractThumbnail } from '../services/thumbnail'
import { uploadProcessedFiles } from '../services/uploader'
import { createTempDir, removeTempDir, ensureTempBaseExists } from '../utils/tempDir'
import { logger } from '../utils/logger'
import type { VideoJobData } from '../types'

async function processVideo(job: { data: VideoJobData; id?: string; updateProgress: (progress: number) => Promise<void> }) {
  const { videoId, rawVideoUrl } = job.data
  let tempDir: string | null = null

  try {
    logger.info({ videoId }, '[Worker] Starting video processing')

    ensureTempBaseExists()
    tempDir = createTempDir()

    await updateVideoStatus(videoId, 'processing', 5)
    await job.updateProgress(5)

    const inputPath = await downloadVideo(rawVideoUrl, tempDir)
    await updateVideoStatus(videoId, 'processing', 20)
    await job.updateProgress(20)

    const hlsResult = await transcodeToHls(inputPath, tempDir)
    await updateVideoStatus(videoId, 'processing', 60)
    await job.updateProgress(60)

    const thumbnailResult = await extractThumbnail(inputPath, tempDir)
    await updateVideoStatus(videoId, 'processing', 75)
    await job.updateProgress(75)

    const uploadResult = await uploadProcessedFiles(videoId, tempDir, thumbnailResult.path)
    await updateVideoStatus(videoId, 'processing', 95)
    await job.updateProgress(95)

    await updateVideoStatus(videoId, 'ready', 100, {
      hlsUrl: uploadResult.hlsUrl,
      thumbnailUrl: uploadResult.thumbnailUrl,
    } as any)
    await job.updateProgress(100)

    logger.info({ videoId, hlsUrl: uploadResult.hlsUrl }, '[Worker] Processing complete')
  } catch (err) {
    const message = err instanceof Error ? err.message : 'Unknown error'
    logger.error({ videoId, error: message }, '[Worker] Processing failed')

    await updateVideoStatus(videoId, 'failed', 0, { error: message } as any)
    throw err
  } finally {
    if (tempDir) {
      removeTempDir(tempDir)
    }
  }
}

const worker = new Worker('video-processing', processVideo, {
  connection: redisConnection,
  concurrency: 2,
  lockDuration: 300000,
})

worker.on('completed', (job) => {
  logger.info({ jobId: job.id, videoId: job.data.videoId }, '[Worker] Job completed')
})

worker.on('failed', (job, err) => {
  logger.error({ jobId: job?.id, error: err.message }, '[Worker] Job failed')
})

worker.on('error', (err) => {
  logger.error({ err }, '[Worker] Worker error')
})

if (require.main === module) {
  logger.info('[Worker] Starting standalone worker...')
}

export { worker }
