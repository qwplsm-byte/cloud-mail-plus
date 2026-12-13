import { describe, it, expect } from 'vitest';
import { readStreamText } from '../src/utils/stream-utils';

describe('readStreamText', () => {

	it('跨分块的多字节 UTF-8 字符不被截断成乱码', async () => {
		const bytes = new TextEncoder().encode('你好，世界');
		//把第一个汉字拆到两个 chunk 里, 模拟网络分块边界落在多字节字符中间
		const stream = new ReadableStream({
			start(controller) {
				controller.enqueue(bytes.slice(0, 1));
				controller.enqueue(bytes.slice(1, 4));
				controller.enqueue(bytes.slice(4));
				controller.close();
			}
		});

		expect(await readStreamText(stream)).toBe('你好，世界');
	});

	it('普通 ASCII 流保持原样', async () => {
		const stream = new Blob(['hello world']).stream();

		expect(await readStreamText(stream)).toBe('hello world');
	});

});
