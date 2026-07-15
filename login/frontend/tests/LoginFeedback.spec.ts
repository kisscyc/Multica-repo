import { mount } from '@vue/test-utils';
import { afterEach, describe, expect, it, vi } from 'vitest';
import LoginFeedback from '@/components/LoginFeedback.vue';

describe('LoginFeedback', () => {
  afterEach(() => {
    vi.useRealTimers();
  });

  it('announces the cooldown and emits when it ends', async () => {
    vi.useFakeTimers();
    const wrapper = mount(LoginFeedback, {
      props: {
        type: 'warning',
        message: '操作过于频繁，请在 {{seconds}} 秒后重试',
        remainingSeconds: 2,
      },
    });

    expect(wrapper.text()).toContain('2 秒');
    await vi.advanceTimersByTimeAsync(2_000);
    expect(wrapper.emitted('cooldown-end')).toHaveLength(1);
  });
});
