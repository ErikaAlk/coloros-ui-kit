import type { Decorator, Preview } from '@storybook/react-vite';
import { useLayoutEffect } from 'react';
import { TooltipGroup } from '@/components/ui/popover';
import '@/styles/index.css';

const withTheme: Decorator = (Story, { globals, parameters }) => {
  useLayoutEffect(() => {
    document.documentElement.classList.toggle('dark', globals.theme === 'dark');
    document.documentElement.dataset.themeColor = globals.themeColor;
  }, [globals.theme, globals.themeColor]);
  return (
    <TooltipGroup>
      {parameters.layout === 'fullscreen' ? (
        <Story />
      ) : (
        <main className="mx-auto w-full max-w-content p-(--co-page-margin)">
          <Story />
        </main>
      )}
    </TooltipGroup>
  );
};

const preview: Preview = {
  decorators: [withTheme],
  globalTypes: {
    theme: { name: '外观', toolbar: { icon: 'contrast', items: [{ value: 'light', title: '浅色' }, { value: 'dark', title: '深色' }], dynamicTitle: true } },
    themeColor: { name: '主题色', toolbar: { icon: 'paintbrush', items: [{ value: '', title: '蓝' }, { value: 'orange', title: '橙' }], dynamicTitle: true } },
  },
  initialGlobals: { theme: 'light', themeColor: '' },
  parameters: {
    layout: 'padded',
    controls: { expanded: true },
    a11y: { test: 'error' },
    backgrounds: { disable: true },
    options: { storySort: { order: ['示例', '操作', '输入', '内容', '浮层', '反馈', '布局', '数据', '展示'] } },
  },
};

export default preview;
