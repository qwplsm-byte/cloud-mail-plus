import { describe, it, expect } from 'vitest';
import { readRawText, senderOf } from '../src/email/email';

function streamOfBytes(bytes, cut) {
	return new ReadableStream({
		start(controller) {
			controller.enqueue(bytes.slice(0, cut));
			controller.enqueue(bytes.slice(cut));
			controller.close();
		}
	});
}

describe('收件原始报文解码', () => {

	it('分块边界切断多字节字符时不会解成乱码', async () => {

		const text = 'Subject: 你好世界\r\n\r\n验证码 1234';
		const bytes = new TextEncoder().encode(text);
		//切在第一个中文字符的 UTF-8 序列中间
		const cut = bytes.indexOf(0xE4) + 1;

		expect(await readRawText(streamOfBytes(bytes, cut))).toBe(text);
	});

	it('缺少 From 头时返回空发件人而不是 undefined', () => {

		expect(senderOf({})).toEqual({ address: '', name: '' });
		expect(senderOf({ from: undefined })).toEqual({ address: '', name: '' });
		expect(senderOf({ from: { name: 'nobody' } })).toEqual({ address: '', name: 'nobody' });
	});
});
