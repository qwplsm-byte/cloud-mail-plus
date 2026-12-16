import test from 'node:test'
import assert from 'node:assert/strict'
import { readStreamText } from '../src/utils/stream-utils.js'

//把字节逐个分块, 强制让多字节字符跨越分块边界
function byteStream(bytes) {
  return new ReadableStream({
    start(controller) {
      for (const byte of bytes) {
        controller.enqueue(Uint8Array.of(byte))
      }
      controller.close()
    }
  })
}

test('跨分块的多字节 UTF-8 字符不能被截断成乱码', async () => {
  const text = '主题：中文邮件，你好世界 😀'
  const bytes = new TextEncoder().encode(text)

  assert.equal(await readStreamText(byteStream(bytes)), text)
})

test('普通 ASCII 与大分块内容保持原样', async () => {
  const text = 'Subject: hello world'
  const bytes = new TextEncoder().encode(text)

  assert.equal(await readStreamText(byteStream(bytes)), text)
})
