import { describe, it, expect } from 'vitest';
import { requirePerms, premKey, permKeyToPaths } from '../src/security/security';
import { isPublicObjectKey } from '../src/api/r2-api';

describe('security route coverage', () => {

	// 主界面背景是全局设置, 与登录页背景一样必须受 setting:set 保护
	it('layout background endpoints are guarded by setting:set', () => {
		const paths = permKeyToPaths(premKey['setting:set']);

		for (const path of ['/setting/setLayoutBackground', '/setting/deleteLayoutBackground']) {
			expect(requirePerms.some(item => path.startsWith(item))).toBe(true);
			expect(paths.some(item => path.startsWith(item))).toBe(true);
		}
	});

	// /oss 未鉴权, 只能暴露对象存储的公开资源, 不能读到同 namespace 的会话/设置等内部键
	it('oss only serves public object prefixes', () => {
		expect(isPublicObjectKey('attachments/abc.png')).toBe(true);
		expect(isPublicObjectKey('static/background/x.png')).toBe(true);
		expect(isPublicObjectKey('voice/1/a.mp3')).toBe(true);

		expect(isPublicObjectKey('setting:')).toBe(false);
		expect(isPublicObjectKey('auth-uid:1')).toBe(false);
		expect(isPublicObjectKey('public_key:')).toBe(false);
		expect(isPublicObjectKey('drive/1/a.pdf')).toBe(false);
	});
});
