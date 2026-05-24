import * as fs from 'fs'
import * as path from 'path'
import { v4 as uuid } from 'uuid'

const TEMP_BASE = path.resolve(__dirname, '..', '..', 'temp')

export function createTempDir(): string {
  const dir = path.join(TEMP_BASE, uuid())
  fs.mkdirSync(dir, { recursive: true })
  return dir
}

export function removeTempDir(dir: string): void {
  try {
    fs.rmSync(dir, { recursive: true, force: true })
  } catch {
  }
}

export function ensureTempBaseExists(): void {
  if (!fs.existsSync(TEMP_BASE)) {
    fs.mkdirSync(TEMP_BASE, { recursive: true })
  }
}
