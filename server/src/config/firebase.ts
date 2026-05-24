import * as path from 'path'

let db: FirebaseFirestore.Firestore | null = null
let adminInstance: typeof import('firebase-admin') | null = null

async function initFirebase() {
  try {
    const admin = require('firebase-admin')
    const serviceAccountPath = process.env.FIREBASE_SERVICE_ACCOUNT_PATH || '../serviceAccountKey.json'
    const resolvedPath = path.resolve(__dirname, '..', '..', serviceAccountPath)

    try {
      const serviceAccount = require(resolvedPath)
      admin.initializeApp({
        credential: admin.credential.cert(serviceAccount),
        projectId: process.env.FIREBASE_PROJECT_ID || serviceAccount.project_id,
      })
      db = admin.firestore()
      adminInstance = admin
      console.log('[Firebase] Initialized')
    } catch {
      console.warn('[Firebase] Service account not found at', resolvedPath)
      console.warn('[Firebase] Running without Firebase — Firestore updates disabled')
    }
  } catch {
    console.warn('[Firebase] firebase-admin not available')
  }
}

const initPromise = initFirebase()

export { db, adminInstance, initPromise }
