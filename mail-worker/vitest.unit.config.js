import { defineConfig } from 'vitest/config';

//纯 Node 单元测试: 不依赖 wrangler/D1/KV 绑定, 用 mock 覆盖对象存储与设置
export default defineConfig({
	test: {
		include: ['test/*.unit.spec.js'],
		environment: 'node'
	}
});
