import * as path from 'path'
import { execFile } from 'child_process'
import { logger } from '../utils/logger'

export interface ThumbnailResult {
  path: string
}

export function extractThumbnail(
  inputPath: string,
  outputDir: string,
  seekTime: string = '00:00:02'
): Promise<ThumbnailResult> {
  return new Promise((resolve, reject) => {
    const outputPath = path.join(outputDir, 'thumbnail.jpg')
    const ffmpegPath = process.env.FFMPEG_PATH || 'ffmpeg'

    const args = [
      '-i', inputPath,
      '-ss', seekTime,
      '-vframes', '1',
      '-q:v', '2',
      '-y',
      outputPath,
    ]

    logger.info({ inputPath, seekTime, outputPath }, '[Thumbnail] Extracting frame')

    execFile(ffmpegPath, args, (error, stdout, stderr) => {
      if (error) {
        logger.error({ error: error.message }, '[Thumbnail] FFmpeg failed')
        reject(error)
        return
      }

      logger.info({ outputPath }, '[Thumbnail] Extracted successfully')
      resolve({ path: outputPath })
    })
  })
}
