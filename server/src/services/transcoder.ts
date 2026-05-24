import * as path from 'path'
import * as fs from 'fs'
import { execFile } from 'child_process'
import { logger } from '../utils/logger'
import { HLS_RENDITIONS, HLS_SEGMENT_DURATION } from '../types'

export interface TranscodeResult {
  outputDir: string
  masterPath: string
}

export function transcodeToHls(
  inputPath: string,
  outputDir: string
): Promise<TranscodeResult> {
  return new Promise((resolve, reject) => {
    const masterPath = path.join(outputDir, 'master.m3u8')
    const ffmpegPath = process.env.FFMPEG_PATH || 'ffmpeg'

    const count = HLS_RENDITIONS.length
    const splitLabels = HLS_RENDITIONS.map((_, i) => `[v${i}]`).join('')
    const audioLabels = HLS_RENDITIONS.map((_, i) => `[a${i}]`).join('')

    const scaleFilters = HLS_RENDITIONS.map(
      (r, i) => `[v${i}]scale=-2:${r.height}[v${i}out]`
    ).join(';')

    const filterComplex = `[0:v]split=${count}${splitLabels};[0:a]asplit=${count}${audioLabels};${scaleFilters}`

    for (let i = 0; i < HLS_RENDITIONS.length; i++) {
      fs.mkdirSync(path.join(outputDir, String(i)), { recursive: true })
    }

    const args: string[] = ['-i', inputPath, '-filter_complex', filterComplex]

    for (let i = 0; i < HLS_RENDITIONS.length; i++) {
      const r = HLS_RENDITIONS[i]
      args.push(
        '-map', `[v${i}out]`,
        `-c:v:${i}`, 'libx264',
        '-crf', '23',
        '-preset', 'veryfast',
        '-maxrate', r.maxrate,
        '-bufsize', r.bufsize,
      )
    }

    for (let i = 0; i < HLS_RENDITIONS.length; i++) {
      const r = HLS_RENDITIONS[i]
      args.push(
        '-map', `[a${i}]`,
        `-c:a:${i}`, 'aac',
        `-b:a:${i}`, r.audioBitrate,
        '-ar', '44100',
      )
    }

    const varStreamMap = HLS_RENDITIONS.map((_, i) => `v:${i},a:${i}`).join(' ')

    args.push(
      '-f', 'hls',
      '-hls_time', String(HLS_SEGMENT_DURATION),
      '-hls_playlist_type', 'vod',
      '-master_pl_name', 'master.m3u8',
      '-var_stream_map', varStreamMap,
      '-hls_segment_filename', path.join(outputDir, '%v', 'segment_%03d.ts'),
      path.join(outputDir, '%v', 'playlist.m3u8'),
    )

    logger.info({ inputPath }, '[Transcoder] Starting FFmpeg HLS transcode')

    const proc = execFile(ffmpegPath, args, {
      maxBuffer: 1024 * 1024 * 100,
    }, (error, stdout, stderr) => {
      if (error) {
        logger.error({ error: error.message, stderr: stderr?.substring(0, 500) }, '[Transcoder] FFmpeg failed')
        reject(error)
        return
      }
      logger.info('[Transcoder] FFmpeg completed successfully')
      resolve({ outputDir, masterPath })
    })

    proc.stderr?.on('data', (data: string) => {
      const match = /time=(\d+:\d+:\d+\.\d+)/.exec(data.toString())
      if (match) {
        logger.info({ time: match[1] }, '[Transcoder] Progress')
      }
    })
  })
}
