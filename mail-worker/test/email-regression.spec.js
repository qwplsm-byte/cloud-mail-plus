import { describe, it, expect } from 'vitest';
import sanitizeEmailHtml from '../src/utils/html-sanitize';
import { readRawMessage } from '../src/email/email';

//邮件正文渲染端会把 <body ...> 用正则裁掉, 属性值里出现 > 时正则会从属性内部断开,
//残留的半截标签(如 <img onerror=...>)会被当成真实元素执行, 因此清洗时必须去掉属性值里的尖括号
describe('sanitizeEmailHtml', () => {
	it('不把 body 属性里的尖括号留给后续的正则裁剪', () => {
		const payload = `<html><body title="><img src=x onerror=alert(1)>" >hello</body></html>`;
		const sanitized = sanitizeEmailHtml(payload);

		expect(sanitized).not.toContain('<img src=x onerror=alert(1)>');

		const cleanedHtml = sanitized.replace(/<\/?body[^>]*>/gi, '');
		expect(cleanedHtml).not.toContain('<img');
		expect(cleanedHtml).not.toContain('onerror=alert(1)>');
	});

	it('style 属性里的 </style> 不能突破到样式表之外', () => {
		const payload = `<html><body style="</style><img src=x onerror=alert(1)>">hi</body></html>`;
		const sanitized = sanitizeEmailHtml(payload);
		const bodyStyle = sanitized.match(/<body[^>]*style="([^"]*)"[^>]*>/i)?.[1] || '';

		expect(bodyStyle).not.toContain('<');
		expect(bodyStyle).not.toContain('>');
		expect(sanitized.replace(/<\/?body[^>]*>/gi, '')).not.toContain('<img');
	});
});

//收件时原始报文是分块读取的, 多字节字符可能被切在两块之间
describe('readRawMessage', () => {
	it('保留跨数据块被切断的多字节字符', async () => {
		const bytes = new TextEncoder().encode('中文测试');
		const stream = new ReadableStream({
			start(controller) {
				//故意在"中"的第 2 个字节后切开
				controller.enqueue(bytes.slice(0, 4));
				controller.enqueue(bytes.slice(4));
				controller.close();
			}
		});

		await expect(readRawMessage(stream)).resolves.toBe('中文测试');
	});
});
