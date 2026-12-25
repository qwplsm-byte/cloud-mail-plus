import { describe, it, expect, afterEach, vi } from 'vitest';
import emailService from '../src/service/email-service';
import attService from '../src/service/att-service';
import settingService from '../src/service/setting-service';
import accountService from '../src/service/account-service';
import BizError from '../src/error/biz-error';

describe('发信附件数量上限', () => {

	afterEach(() => {
		vi.restoreAllMocks();
	});

	it('超过 10 个附件时必须在发信前拒绝, 不能发出去之后再抛错', async () => {

		vi.spyOn(settingService, 'query').mockResolvedValue({
			resendTokens: {},
			r2Domain: '',
			send: 1
		});
		vi.spyOn(attService, 'toImageUrlHtml').mockResolvedValue({ imageDataList: [], html: '<p>x</p>' });
		const accountSpy = vi.spyOn(accountService, 'selectById');

		const attachments = Array.from({ length: 11 }, (_, index) => ({
			content: 'eA==',
			filename: `f${index}.txt`,
			type: 'text/plain'
		}));

		await expect(emailService.send({ env: {} }, {
			accountId: 1,
			receiveEmail: ['a@example.com'],
			subject: 's',
			text: 't',
			content: '<p>x</p>',
			attachments
		}, 9)).rejects.toBeInstanceOf(BizError);

		//没有走到查询发件账号, 说明在真正发信之前就拦下了
		expect(accountSpy).not.toHaveBeenCalled();
	});
});
