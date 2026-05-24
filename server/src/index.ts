import 'dotenv/config'
import express from 'express'
import cors from 'cors'
import { redisConnection, waitForRedis } from './config/redis'
import { initPromise } from './config/firebase'
import { queueEvents } from './queue/queueEvents'
import { worker } from './workers/videoWorker'
import videoRoutes from './routes/videos'
import { logger } from './utils/logger'
import { ensureTempBaseExists } from './utils/tempDir'

const PORT = parseInt(process.env.PORT || '3000', 10)

async function bootstrap() {
  ensureTempBaseExists()

  await Promise.all([
    waitForRedis(),
    initPromise,
  ])

  const app = express()

  app.use(cors())
  app.use(express.json())

  app.get('/health', (_req, res) => {
    res.json({ status: 'ok', timestamp: new Date().toISOString() })
  })

  app.use('/videos', videoRoutes)

  app.listen(PORT, () => {
    logger.info({ port: PORT }, '[Server] Vid_up backend running')
  })

  process.on('SIGTERM', async () => {
    logger.info('[Server] Shutting down...')
    await worker.close()
    await redisConnection.quit()
    process.exit(0)
  })

  process.on('SIGINT', async () => {
    logger.info('[Server] Shutting down...')
    await worker.close()
    await redisConnection.quit()
    process.exit(0)
  })
}

bootstrap().catch((err) => {
  logger.error({ err }, '[Server] Failed to start')
  process.exit(1)
})
