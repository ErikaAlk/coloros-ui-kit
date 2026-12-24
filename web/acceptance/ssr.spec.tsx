import { expect, test } from '@playwright/test';
import { renderToString } from 'react-dom/server';
import { SsrDemo } from '../src/stories/ssr-demo';
import { open } from './checks';
import { targetsFile } from './targets';

test.skip(Boolean(targetsFile), '只验收本库组件');

test('在没有浏览器对象的环境里渲染整页', ({}, info) => {
  test.skip(info.project.name !== 'pc');
  expect(typeof window).toBe('undefined');
  const html = renderToString(<SsrDemo />);
  for (const text of ['笔记', '自动同步', '城市步行路线', '阅读时长', 'aria-valuenow="21"']) expect(html).toContain(text);
});

test('服务端 HTML 与浏览器首屏一致，水合无报错', async ({ page }) => {
  const errors: string[] = [];
  page.on('pageerror', (error) => errors.push(error.message));
  page.on('console', (message) => message.type() === 'error' && !message.text().startsWith('Failed to load resource') && errors.push(message.text()));
  await open(page, { name: '水合', url: `/iframe.html?id=${encodeURIComponent('工程-服务端渲染--水合')}&viewMode=story`, ready: '#storybook-root > *' }, 'light');
  await expect(page.getByTestId('hydration')).toHaveText('水合一致');
  expect(errors).toEqual([]);
});
