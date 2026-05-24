import { Queue } from 'bullmq'
import { redisConnection } from '../config/redis'
import { logger } from '../utils/logger'

export const videoQueue = new Queue('video-processing', {
  connection: redisConnection,
  defaultJobOptions: {
    attempts: 3,
    backoff: {
      type: 'exponential',
      delay: 5000,
    },
    removeOnComplete: {
      age: 3600,
      count: 100,
    },
    removeOnFail: {
      age: 86400,
    },
  },
})

videoQueue.on('error', (err) => {
  logger.error({ err }, '[Queue] Queue error')
})

export async function addVideoJob(data: {
  videoId: string
  userId: string
  rawVideoUrl: string
}): Promise<string> {
  const job = await videoQueue.add('transcode-video', data, {
    jobId: data.videoId,
  })
  logger.info({ jobId: job.id, videoId: data.videoId }, '[Queue] Job added')
  return job.id ?? ''
}
