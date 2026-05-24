export type VideoStatus = 'uploaded' | 'queued' | 'processing' | 'ready' | 'failed'

export interface VideoDocument {
  videoId: string
  userId: string
  rawVideoUrl: string
  thumbnailUrl: string | null
  hlsUrl: string | null
  status: VideoStatus
  progress: number
  error: string | null
  createdAt: FirebaseFirestore.Timestamp | null
  updatedAt: FirebaseFirestore.Timestamp | null
}

export interface ProcessVideoRequest {
  videoId: string
  userId: string
  rawVideoUrl: string
}

export interface ProcessVideoResponse {
  jobId: string
  videoId: string
  status: 'queued'
}

export interface VideoJobData {
  videoId: string
  userId: string
  rawVideoUrl: string
}

export interface HlsRendition {
  name: string
  resolution: string
  width: number
  height: number
  bitrate: string
  maxrate: string
  bufsize: string
  audioBitrate: string
}

export const HLS_RENDITIONS: HlsRendition[] = [
  {
    name: '360p',
    resolution: '640x360',
    width: 640,
    height: 360,
    bitrate: '800k',
    maxrate: '856k',
    bufsize: '1600k',
    audioBitrate: '64k',
  },
  {
    name: '720p',
    resolution: '1280x720',
    width: 1280,
    height: 720,
    bitrate: '2800k',
    maxrate: '2996k',
    bufsize: '5600k',
    audioBitrate: '128k',
  },
  {
    name: '1080p',
    resolution: '1920x1080',
    width: 1920,
    height: 1080,
    bitrate: '5000k',
    maxrate: '5350k',
    bufsize: '10000k',
    audioBitrate: '192k',
  },
]

export const HLS_SEGMENT_DURATION = 6

export interface ProgressPayload {
  videoId: string
  progress: number
  status: VideoStatus
  error?: string
}
