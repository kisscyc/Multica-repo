import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';
import CaptchaInput from '@/components/CaptchaInput.vue';

describe('CaptchaInput', () => {
  it('exposes an accessible retry action when the image is unavailable', async () => {
    const wrapper = mount(CaptchaInput, {
      props: {
        modelValue: '',
        captchaId: '',
        imageData: '',
        error: '验证码加载失败，请重试',
      },
    });

    const retry = wrapper.get('button.captcha-retry');
    expect(retry.text()).toContain('重试');
    await retry.trigger('click');
    expect(wrapper.emitted('refresh')).toHaveLength(1);
    expect(wrapper.get('[role="alert"]').text()).toContain('验证码加载失败');
  });

  it('blocks refresh while disabled', async () => {
    const wrapper = mount(CaptchaInput, {
      props: {
        modelValue: 'A7K9',
        captchaId: 'cpt-1',
        imageData: 'data:image/png;base64,abc',
        disabled: true,
      },
    });

    await wrapper.get('.refresh-button').trigger('click');
    expect(wrapper.emitted('refresh')).toBeUndefined();
  });
});
