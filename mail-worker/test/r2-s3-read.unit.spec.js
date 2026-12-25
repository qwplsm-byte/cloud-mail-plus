import { describe, it, expect, beforeEach, vi } from 'vitest';

vi.mock('../src/service/s3-service', () => ({
	default: {
		getObj: vi.fn(),
		putObj: vi.fn(),
		deleteObj: vi.fn()
	}
}));

vi.mock('../src/service/kv-obj-service', () => ({
	default: {
		getObj: vi.fn()
	}
}));

vi.mock('../src/service/setting-service', () => ({
	default: {
		query: vi.fn()
	}
}));

import s3Service from '../src/service/s3-service';
import kvObjService from '../src/service/kv-obj-service';
import settingService from '../src/service/setting-service';
import r2Service from '../src/service/r2-service';

describe('对象读取按当前存储类型分流', () => {

	beforeEach(() => {
		vi.clearAllMocks();
	});

	it('S3 存储必须走 S3 读取, 不能误读 KV', async () => {

		settingService.query.mockResolvedValue({ storageType: 's3' });
		s3Service.getObj.mockResolvedValue(new Response('from-s3'));

		const c = { env: { r2: {} } };
		const res = await r2Service.toObjResp(c, 'attachments/a.png');

		expect(s3Service.getObj).toHaveBeenCalledWith(c, 'attachments/a.png');
		expect(kvObjService.getObj).not.toHaveBeenCalled();
		expect(await res.text()).toBe('from-s3');
	});
});
