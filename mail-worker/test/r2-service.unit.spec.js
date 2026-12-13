import { describe, it, expect, vi, beforeEach } from 'vitest';

vi.mock('../src/service/setting-service', () => ({
	default: { query: vi.fn() }
}));

vi.mock('../src/service/s3-service', () => ({
	default: { getObj: vi.fn() }
}));

vi.mock('../src/service/kv-obj-service', () => ({
	default: { getObj: vi.fn() }
}));

import r2Service from '../src/service/r2-service';
import settingService from '../src/service/setting-service';
import s3Service from '../src/service/s3-service';
import kvObjService from '../src/service/kv-obj-service';

describe('r2Service.toObjResp 存储类型路由', () => {

	beforeEach(() => {
		vi.clearAllMocks();
	});

	it('S3 生效时从 S3 读取对象, 不能再回落到 KV', async () => {
		settingService.query.mockResolvedValue({ storageType: 's3' });
		const s3Response = new Response('object');
		s3Service.getObj.mockResolvedValue(s3Response);
		kvObjService.getObj.mockResolvedValue(null);

		const c = { env: {}, req: { headers: new Headers() } };
		const res = await r2Service.toObjResp(c, 'attachments/a.png');

		expect(s3Service.getObj).toHaveBeenCalledWith(c, 'attachments/a.png');
		expect(kvObjService.getObj).not.toHaveBeenCalled();
		expect(res).toBe(s3Response);
	});

	it('S3 未命中时回退 KV, 兼容切换存储前的历史对象', async () => {
		settingService.query.mockResolvedValue({ storageType: 's3' });
		s3Service.getObj.mockRejectedValue(new Error('NoSuchKey'));
		const kvResponse = new Response('legacy');
		kvObjService.getObj.mockResolvedValue(kvResponse);

		const c = { env: {}, req: { headers: new Headers() } };
		const res = await r2Service.toObjResp(c, 'static/background/a.png');

		expect(kvObjService.getObj).toHaveBeenCalledWith(c, 'static/background/a.png');
		expect(res).toBe(kvResponse);
	});

	it('KV 生效时仍从 KV 读取', async () => {
		settingService.query.mockResolvedValue({ storageType: 'kv' });
		const kvResponse = new Response('kv');
		kvObjService.getObj.mockResolvedValue(kvResponse);

		const c = { env: {}, req: { headers: new Headers() } };
		const res = await r2Service.toObjResp(c, 'attachments/b.png');

		expect(s3Service.getObj).not.toHaveBeenCalled();
		expect(res).toBe(kvResponse);
	});

});
