import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '@playwright/test';
import { craft, open, overflow, settle, spacing, targets, walkFocus, type Theme } from './checks';
import { loadTargets } from './targets';

const themes: Theme[] = ['light', 'dark'];

for (const target of loadTargets()) {
  for (const theme of themes) {
    test(`${target.name}（${theme === 'light' ? '浅色' : '深色'}）`, async ({ page }, info) => {
      const errors: string[] = [];
      page.on('pageerror', (error) => errors.push(error.message));
      page.on('console', (message) => message.type() === 'error' && !message.text().startsWith('Failed to load resource') && errors.push(message.text()));
      page.on('response', (response) => response.status() >= 400 && !response.url().endsWith('/favicon.ico') && errors.push(`${response.status()} ${response.url()}`));
      await open(page, target, theme);
      await settle(page);
      const shot = await page.screenshot({ path: `dist/acceptance/shots/${info.project.name}/${target.name}-${theme}.png` });
      expect(shot.byteLength).toBeGreaterThan(1000);

      expect.soft(errors, '控制台报错').toEqual([]);
      expect.soft(await overflow(page), '溢出').toEqual([]);
      expect.soft(await spacing(page), '容器间距').toEqual([]);
      expect.soft(await targets(page), '命中区').toEqual([]);
      expect.soft(await craft(page), '版式与内容').toEqual([]);

      const background = await page.evaluate(() => getComputedStyle(document.body).backgroundColor);
      const [r = 0] = (background.match(/[\d.]+/g) ?? []).map(Number);
      expect.soft(theme === 'dark' ? r < 60 : r > 200, `底色随外观切换：${background}`).toBe(true);

      const pseudo = /按压|聚焦|悬停/.test(target.state ?? '');
      if ((info.project.name === 'phone' || info.project.name === 'pc') && !pseudo) {
        const { violations } = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa', 'wcag22aa']).disableRules(['target-size']).exclude('[aria-disabled=true]').analyze();
        const contrast = violations.filter((v) => v.id === 'color-contrast').flatMap((v) => v.nodes.map((n) => ({ target: n.target.join(' '), ratio: Number(n.any[0]?.data?.contrastRatio ?? 0), message: n.any[0]?.message ?? '' })));
        // COUI 原色里有低于 4.5:1 的组合（例如主色底白字 3.8:1），按“完全照 COUI 原样”保留并记录；低于 3:1 一律不通过
        for (const item of contrast.filter((c) => c.ratio >= 3)) info.annotations.push({ type: '对比度低于 4.5', description: `${item.target} ${item.ratio}` });
        expect.soft(contrast.filter((c) => c.ratio < 3), '文字对比度不低于 3:1').toEqual([]);
        expect.soft(violations.filter((v) => v.id !== 'color-contrast').map((v) => `${v.id}：${v.nodes.map((n) => `${n.target.join(' ')} ${n.any[0]?.message ?? ''}`).slice(0, 3).join('；')}`), '无障碍').toEqual([]);
      }
      if (info.project.name === 'pc' && theme === 'light' && !pseudo) {
        const steps = await walkFocus(page);
        expect.soft(steps.filter((s) => !s.ring).map((s) => s.label), '焦点环可见').toEqual([]);
      }
    });
  }
}
