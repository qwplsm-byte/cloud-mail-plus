import { describe, it, expect, afterEach, vi } from 'vitest';
import driveService from '../src/service/drive-service';
import BizError from '../src/error/biz-error';

// 用内存里的目录树替换数据库访问, 只保留被测的"复制"判定与递归保护逻辑
function useTree(tree) {
	vi.spyOn(driveService, 'selectById')
		.mockImplementation(async (c, id) => tree[id] || null);
	vi.spyOn(driveService, 'selectByIds')
		.mockImplementation(async (c, ids) => ids.map(id => tree[id]).filter(Boolean));
}

describe('drive copy 递归保护', () => {
	afterEach(() => {
		vi.restoreAllMocks();
	});

	it('把文件夹复制到自身时应直接报错, 不进入递归复制', async () => {
		useTree({
			1: { driveId: 1, parentId: 0, name: 'A', isDir: 1 }
		});
		const copyNode = vi.spyOn(driveService, 'copyNode').mockResolvedValue(1);

		await expect(driveService.copy({}, { ids: [1], targetId: 1 }, 9))
			.rejects.toBeInstanceOf(BizError);
		expect(copyNode).not.toHaveBeenCalled();
	});

	it('把文件夹复制到自己的子目录时应直接报错', async () => {
		useTree({
			1: { driveId: 1, parentId: 0, name: 'A', isDir: 1 },
			2: { driveId: 2, parentId: 1, name: 'B', isDir: 1 },
			3: { driveId: 3, parentId: 2, name: 'C', isDir: 1 }
		});
		const copyNode = vi.spyOn(driveService, 'copyNode').mockResolvedValue(1);

		await expect(driveService.copy({}, { ids: [1], targetId: 3 }, 9))
			.rejects.toBeInstanceOf(BizError);
		expect(copyNode).not.toHaveBeenCalled();
	});

	it('复制到无关目录时仍然正常执行', async () => {
		useTree({
			1: { driveId: 1, parentId: 0, name: 'A', isDir: 1 },
			2: { driveId: 2, parentId: 0, name: 'B', isDir: 1 }
		});
		const copyNode = vi.spyOn(driveService, 'copyNode').mockResolvedValue(1);

		await expect(driveService.copy({}, { ids: [1], targetId: 2 }, 9))
			.resolves.toEqual({ count: 1 });
		expect(copyNode).toHaveBeenCalledTimes(1);
	});
});
