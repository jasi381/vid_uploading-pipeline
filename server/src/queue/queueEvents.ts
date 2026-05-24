import { QueueEvents } from 'bullmq'
import { redisConnection } from '../config/redis'
import { updateVideoStatus } from '../services/firestore'
import { logger } from '../utils/logger'

const queueEvents = new QueueEvents('video-processing', {
  connection: redisConnection,
})

queueEvents.on('completed', async ({ jobId }) => {
  logger.info({ jobId }, '[QueueEvents] Job completed')
})

queueEvents.on('failed', async ({ jobId, failedReason }) => {
  logger.info({ jobId, failedReason }, '[QueueEvents] Job failed')

  await updateVideoStatus(jobId, 'failed', 0, {
    error: failedReason,
  } as any)
})

queueEvents.on('progress', async ({ jobId, data }) => {
  const progress = data as number
  logger.info({ jobId, progress }, '[QueueEvents] Job progress')
})

export { queueEvents }
