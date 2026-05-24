import * as fs from 'fs'
import * as path from 'path'
import * as https from 'https'
import * as http from 'http'
import { URL } from 'url'
import { logger } from '../utils/logger'

export async function downloadVideo(url: string, outputDir: string): Promise<string> {
  const parsed = new URL(url)
  const ext = path.extname(parsed.pathname) || '.mp4'
  const outputPath = path.join(outputDir, `input${ext}`)

  logger.info({ url, outputPath }, '[Download] Starting video download')

  return new Promise((resolve, reject) => {
    const file = fs.createWriteStream(outputPath)
    const protocol = url.startsWith('https') ? https : http

    protocol
      .get(url, (response) => {
        const totalSize = parseInt(response.headers['content-length'] || '0', 10)
        let downloaded = 0

        if (response.statusCode !== 200) {
          reject(new Error(`Download failed with status ${response.statusCode}`))
          return
        }

        response.on('data', (chunk: Buffer) => {
          downloaded += chunk.length
          file.write(chunk)
        })

        response.on('end', () => {
          file.end()
          logger.info({ outputPath, size: downloaded }, '[Download] Complete')
          resolve(outputPath)
        })

        response.on('error', (err) => {
          file.close()
          fs.unlinkSync(outputPath)
          reject(err)
        })
      })
      .on('error', (err) => {
        file.close()
        fs.unlinkSync(outputPath)
        reject(err)
      })
  })
}
