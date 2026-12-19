import r2Service from '../service/r2-service';
import constant from '../const/constant';
import app from '../hono/hono';

// 只允许经 /oss/ 读取对象存储里的公开资源
// KV 模式下对象和会话/设置等内部键共用同一个 namespace, 不限制前缀会泄露 auth-uid:/setting:/public_key: 等内容
const PUBLIC_OBJECT_PREFIXES = [constant.ATTACHMENT_PREFIX, 'static/', constant.VOICE_PREFIX];

export function isPublicObjectKey(key) {
	return typeof key === 'string' && PUBLIC_OBJECT_PREFIXES.some(prefix => key.startsWith(prefix));
}

app.get('/oss/*', async (c) => {
	const key = c.req.path.split('/oss/')[1];

	if (!isPublicObjectKey(key)) {
		return c.notFound();
	}

	const obj = await r2Service.getObj(c, key);
	return new Response(obj.body, {
		headers: {
			'Content-Type': obj.httpMetadata?.contentType || 'application/octet-stream',
			'Content-Disposition': obj.httpMetadata?.contentDisposition || null
		}
	});
});
