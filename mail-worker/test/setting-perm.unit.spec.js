import { describe, it, expect } from 'vitest';
import { requirePerms, premKey } from '../src/security/security';

describe('全局设置接口权限', () => {

	it('删除布局背景必须纳入设置修改权限, 普通用户不能直接调用', () => {

		expect(requirePerms).toContain('/setting/deleteLayoutBackground');
		expect(premKey['setting:set']).toContain('/setting/deleteLayoutBackground');
	});
});
