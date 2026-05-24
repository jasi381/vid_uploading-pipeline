import IORedis from 'ioredis'

const REDIS_HOST = process.env.REDIS_HOST || 'localhost'
const REDIS_PORT = parseInt(process.env.REDIS_PORT || '6379', 10)

export const redisConnection = new IORedis({
  host: REDIS_HOST,
  port: REDIS_PORT,
  maxRetriesPerRequest: null,
  enableReadyCheck: false,
})

redisConnection.on('connect', () => {
  console.log('[Redis] Connected')
})

redisConnection.on('error', (err) => {
  console.error('[Redis] Error:', err.message)
})

export async function waitForRedis(): Promise<void> {
  return new Promise((resolve, reject) => {
    const timeout = setTimeout(() => reject(new Error('Redis connection timeout')), 10000)
    redisConnection.once('ready', () => {
      clearTimeout(timeout)
      resolve()
    })
  })
}
