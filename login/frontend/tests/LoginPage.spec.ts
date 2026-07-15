import { flushPromises, mount } from '@vue/test-utils';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import LoginPage from '@/pages/login/LoginPage.vue';
import { AuthApiError } from '@/api/auth';

const apiMocks = vi.hoisted(() => ({
  createCaptcha: vi.fn(),
  refreshCaptcha: vi.fn(),
  login: vi.fn(),
}));

vi.mock('@/api/auth', async (importOriginal) => {
  const original = await importOriginal<typeof import('@/api/auth')>();
  return { ...original, ...apiMocks };
});

const challenge = {
  captchaId: 'cpt-1',
  imageData: 'data:image/png;base64,abc',
  expiresInSeconds: 120,
};

async function fillValidForm(wrapper: ReturnType<typeof mount>) {
  await wrapper.get('#account').setValue('operator01');
  await wrapper.get('#password').setValue('password123');
  await wrapper.get('#captcha-code').setValue('A7K9');
}

describe('LoginPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    apiMocks.createCaptcha.mockResolvedValue(challenge);
    apiMocks.refreshCaptcha.mockResolvedValue({ ...challenge, captchaId: 'cpt-2' });
  });

  it('loads the initial captcha and prevents duplicate submissions', async () => {
    let resolveLogin: (() => void) | undefined;
    apiMocks.login.mockImplementation(
      () => new Promise<void>((resolve) => {
        resolveLogin = resolve;
      }),
    );

    const wrapper = mount(LoginPage);
    await flushPromises();
    await fillValidForm(wrapper);
    await wrapper.get('form').trigger('submit');
    await wrapper.get('form').trigger('submit');

    expect(apiMocks.createCaptcha).toHaveBeenCalledTimes(1);
    expect(apiMocks.login).toHaveBeenCalledTimes(1);
    expect(wrapper.get('.submit-button').attributes('disabled')).toBeDefined();
    resolveLogin?.();
  });

  it('refreshes the captcha and shows a field error when it expires', async () => {
    apiMocks.login.mockRejectedValue(new AuthApiError({ code: 'AUTH_CAPTCHA_EXPIRED', status: 400 }));
    const wrapper = mount(LoginPage);
    await flushPromises();
    await fillValidForm(wrapper);
    await wrapper.get('form').trigger('submit');
    await flushPromises();

    expect(apiMocks.refreshCaptcha).toHaveBeenCalledWith('cpt-1');
    expect(wrapper.text()).toContain('验证码错误或已过期，请重新输入');
  });
});
