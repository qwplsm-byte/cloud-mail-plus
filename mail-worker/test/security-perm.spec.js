import { describe, it, expect } from 'vitest';
import { isRequirePermPath } from '../src/security/security';

describe('security permission path matching', () => {
	it('requires setting:set for layout background writes and deletes', () => {
		// 删除全局布局背景是站点级操作, 普通用户不能绕过权限直接清空并删除对象存储文件
		expect(isRequirePermPath('/setting/deleteLayoutBackground')).toBe(true);
		expect(isRequirePermPath('/setting/setLayoutBackground')).toBe(true);
	});

	it('keeps permission-covered and user-scoped routes distinct', () => {
		expect(isRequirePermPath('/setting/set')).toBe(true);
		expect(isRequirePermPath('/email/list')).toBe(false);
	});
});
