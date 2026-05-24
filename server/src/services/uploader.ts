import * as fs from 'fs'
import * as path from 'path'
import { cloudinary, isConfigured } from '../config/cloudinary'
import { logger } from '../utils/logger'

export interface UploadResult {
  hlsUrl: string
  thumbnailUrl: string
  publicId: string
}

function walkDirectory(dir: string): string[] {
  const files: string[] = []
  const entries = fs.readdirSync(dir, { withFileTypes: true })

  for (const entry of entries) {
    const fullPath = path.join(dir, entry.name)
    if (entry.isDirectory()) {
      files.push(...walkDirectory(fullPath))
    } else {
      files.push(fullPath)
    }
  }

  return files
}

export async function uploadProcessedFiles(
  videoId: string,
  hlsDir: string,
  thumbnailPath: string
): Promise<UploadResult> {
  const folder = `videos/${videoId}`

  if (!isConfigured) {
    logger.warn('[Uploader] Cloudinary not configured — skipping upload')
    return {
      hlsUrl: `https://mock.cloudinary.com/${folder}/master.m3u8`,
      thumbnailUrl: `https://mock.cloudinary.com/${folder}/thumbnail.jpg`,
      publicId: folder,
    }
  }
  const hlsFiles = walkDirectory(hlsDir)

  logger.info({ folder, fileCount: hlsFiles.length }, '[Uploader] Starting upload')

  for (const filePath of hlsFiles) {
    const relativePath = path.relative(hlsDir, filePath)
    const publicId = `${folder}/${relativePath.replace(/\.ts$/, '').replace(/\.m3u8$/, '')}`

    const ext = path.extname(filePath).toLowerCase()
    const isPlaylist = ext === '.m3u8'
    const isSegment = ext === '.ts'

    if (isPlaylist) {
      await cloudinary.uploader.upload(filePath, {
        public_id: publicId,
        resource_type: 'raw',
        type: 'upload',
        folder: '',
        overwrite: true,
      })
      logger.info({ publicId }, '[Uploader] Uploaded playlist')
    } else if (isSegment) {
      await cloudinary.uploader.upload(filePath, {
        public_id: publicId,
        resource_type: 'video',
        type: 'upload',
        folder: '',
        overwrite: true,
      })
    }
  }

  const thumbnailUpload = await cloudinary.uploader.upload(thumbnailPath, {
    public_id: `${folder}/thumbnail`,
    resource_type: 'image',
    type: 'upload',
    overwrite: true,
  })

  const masterPublicId = `${folder}/master`
  const hlsUrl = cloudinary.url(`${masterPublicId}.m3u8`, {
    resource_type: 'raw',
    secure: true,
  })
  const thumbnailUrl = cloudinary.url(`${folder}/thumbnail`, {
    secure: true,
  })

  logger.info({ hlsUrl, thumbnailUrl }, '[Uploader] Upload complete')

  return {
    hlsUrl,
    thumbnailUrl,
    publicId: folder,
  }
}
