import axios from 'axios'

const BASE_URL = 'http://localhost:8123/api'

const instance = axios.create({
  baseURL: BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
})

export const chatWithLoveAppSse = (message, chatId, onMessage, onError, onComplete) => {
  const url = `${BASE_URL}/ai/love_app/chat/sse?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`

  const eventSource = new EventSource(url)
  let hasReceivedData = false

  eventSource.onmessage = (event) => {
    if (event.data) {
      hasReceivedData = true
      onMessage(event.data)
    }
  }

  eventSource.onerror = (error) => {
    console.error('SSE Error:', error)
    eventSource.close()
    if (onComplete) {
      onComplete()
    }
  }

  return eventSource
}

export const chatWithManusSse = (message, onMessage, onError, onComplete) => {
  const url = `${BASE_URL}/ai/manus/chat?message=${encodeURIComponent(message)}`

  const eventSource = new EventSource(url)

  eventSource.onmessage = (event) => {
    if (event.data) {
      onMessage(event.data)
    }
  }

  eventSource.onerror = (error) => {
    console.error('SSE Error:', error)
    eventSource.close()
    if (onComplete) {
      onComplete()
    }
  }

  return eventSource
}

export default instance
