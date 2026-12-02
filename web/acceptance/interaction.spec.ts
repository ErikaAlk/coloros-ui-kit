import { expect, test, type Page } from '@playwright/test';
import { CoTokens } from '../tokens.g';
import { open, settle, walkFocus } from './checks';
import { targetsFile, type Target } from './targets';

test.skip(Boolean(targetsFile), '只验收本库组件');

const story = (id: string): Target => ({ name: id, url: `/iframe.html?id=${encodeURIComponent(id)}&viewMode=story`, ready: '#storybook-root > *' });
const touch = (name: string) => name === 'phone' || name.startsWith('tablet');
const box = async (page: Page, selector: string) => {
  const b = await page.locator(selector).first().boundingBox();
  if (!b) throw new Error(`找不到 ${selector}`);
  return b;
};
const running = (page: Page) => page.evaluate(() => document.getAnimations().filter((a) => a.playState === 'running' && Number(a.effect?.getComputedTiming().activeDuration) > 1).length);

test.describe('布局', () => {
  test('一级导航与双栏随窗口分级变化', async ({ page }, info) => {
    await open(page, story('布局-应用骨架--默认'), 'light');
    const expected = { phone: 'compact', 'tablet-portrait': 'medium', 'tablet-landscape': 'expanded', pc: 'expanded', wide: 'wide' }[info.project.name];
    await expect(page.locator('[data-slot=app-shell]')).toHaveAttribute('data-window-class', expected ?? '');
    const visible = async (slot: string) => page.locator(`[data-slot=${slot}]`).first().isVisible();
    expect(await visible('floating-nav-bar')).toBe(info.project.name === 'phone');
    expect(await visible('rail')).toBe(info.project.name === 'tablet-portrait');
    expect(await visible('sidebar')).toBe(['tablet-landscape', 'pc', 'wide'].includes(info.project.name));
    const twoPane = info.project.name !== 'phone';
    await expect(page.locator('[data-slot=list-detail]')).toHaveAttribute('data-expanded', String(twoPane));
    if (twoPane) {
      const pane = await box(page, '[data-slot=list-detail] > div');
      expect(pane.width).toBeGreaterThanOrEqual(CoTokens.adaptive.listMin - 1);
      expect(pane.width).toBeLessThanOrEqual(CoTokens.adaptive.listMax + 1);
    }
    await page.getByRole('button', { name: /长跑训练/ }).click();
    await expect(page.getByRole('heading', { name: '长跑训练的恢复周怎么排' })).toBeVisible();
    expect(await page.getByRole('heading', { name: '笔记', exact: true }).isVisible()).toBe(twoPane);
  });

  test('设置内容列不超过 720 并居中', async ({ page }) => {
    await open(page, story('布局-应用骨架--设置'), 'light');
    const column = await box(page, '[data-slot=list-group]');
    expect(column.width).toBeLessThanOrEqual(CoTokens.layout.contentMax + 1);
    const heading = await box(page, '[data-slot=page] h1');
    expect(Math.abs(heading.x - column.x)).toBeLessThanOrEqual(42);
  });

  test('分隔条可用键盘调宽', async ({ page }, info) => {
    test.skip(info.project.name === 'phone');
    await open(page, story('布局-应用骨架--默认'), 'light');
    const separator = page.getByRole('separator');
    await separator.focus();
    const before = Number(await separator.getAttribute('aria-valuenow'));
    await page.keyboard.press('ArrowLeft');
    expect(Number(await separator.getAttribute('aria-valuenow'))).toBeLessThan(before);
  });

  test('Tab 顺序与视觉顺序一致，焦点环可见且不被遮住', async ({ page }) => {
    await open(page, story('布局-应用骨架--设置'), 'light');
    const steps = await walkFocus(page);
    expect(steps.length).toBeGreaterThan(5);
    expect(steps[0]?.label).toBe('跳到内容');
    expect(steps.filter((s) => !s.ring).map((s) => s.label)).toEqual([]);
    expect(steps.filter((s) => s.covered && s.label !== '跳到内容').map((s) => s.label)).toEqual([]);
    const rows = steps.filter((s) => s.x > 260 || (page.viewportSize()?.width ?? 0) < 600).filter((s) => ['自动同步', '护眼'].includes(s.label));
    expect(rows.map((s) => s.y)).toEqual([...rows.map((s) => s.y)].sort((a, b) => a - b));
  });

  test('方向键在导航项之间移动', async ({ page }, info) => {
    await open(page, story('布局-应用骨架--默认'), 'light');
    const items = page.locator('[data-nav-item]:visible');
    await items.first().focus();
    await page.keyboard.press(info.project.name === 'phone' ? 'ArrowRight' : 'ArrowDown');
    await expect(items.nth(1)).toBeFocused();
    await page.keyboard.press('End');
    await expect(items.last()).toBeFocused();
  });
});

test.describe('弹层', () => {
  test('危险确认默认聚焦取消，Esc 关闭后焦点回到触发按钮', async ({ page }) => {
    await open(page, story('浮层-弹层--默认'), 'light');
    const trigger = page.getByRole('button', { name: '删除笔记' });
    await trigger.focus();
    await page.keyboard.press('Enter');
    await expect(page.getByRole('button', { name: '取消' })).toBeFocused();
    await page.keyboard.press('Tab');
    await page.keyboard.press('Tab');
    await expect(page.getByRole('button', { name: '取消' })).toBeFocused();
    const dialog = await box(page, '[data-slot=dialog]');
    expect(dialog.width).toBeLessThanOrEqual(CoTokens.dialog.maxWidth + 1);
    await page.keyboard.press('Escape');
    await expect(page.getByRole('alertdialog')).toHaveCount(0);
    await expect(trigger).toBeFocused();
  });

  test('普通确认默认聚焦动作', async ({ page }) => {
    await open(page, story('浮层-弹层--普通确认'), 'light');
    await expect(page.getByRole('button', { name: '恢复 3 篇' })).toBeFocused();
  });

  test('面板：手机贴底可下拉关闭，其他视口居中不超过 540', async ({ page }, info) => {
    await open(page, story('浮层-弹层--面板'), 'light');
    await settle(page);
    const panel = await box(page, '[data-slot=panel]');
    const size = page.viewportSize() ?? { width: 0, height: 0 };
    if (info.project.name === 'phone') {
      expect(Math.round(panel.y + panel.height)).toBe(size.height);
      expect(Math.round(panel.width)).toBe(size.width);
      await page.mouse.move(size.width / 2, panel.y + 14);
      await page.mouse.down();
      for (let i = 1; i <= 10; i += 1) await page.mouse.move(size.width / 2, panel.y + 14 + i * 30);
      await page.mouse.up();
      await expect(page.locator('[data-slot=panel]')).toHaveCount(0);
    } else {
      expect(panel.width).toBeLessThanOrEqual(CoTokens.layout.panelMax + 1);
      expect(Math.abs(panel.x + panel.width / 2 - size.width / 2)).toBeLessThan(2);
      await page.keyboard.press('Escape');
      await expect(page.locator('[data-slot=panel]')).toHaveCount(0);
    }
  });

  test('未保存的面板第一次关闭只提示，提示与关闭方式一致', async ({ page }, info) => {
    const panel = page.locator('[data-slot=panel]');
    const hint = page.locator('[data-slot=panel] [role=status]');
    const attempts: [string, () => Promise<void>][] = [
      ['再按一次 Esc 关闭', () => page.keyboard.press('Escape')],
      ['再点一次“取消”关闭', () => page.getByRole('button', { name: '取消' }).click()],
      ['再点一次空白处关闭', () => page.mouse.click(4, 4)],
    ];
    if (info.project.name === 'phone') {
      attempts.push([
        '再次下拉关闭',
        async () => {
          const b = await box(page, '[data-slot=panel]');
          await page.mouse.move(b.x + b.width / 2, b.y + 14);
          await page.mouse.down();
          for (let i = 1; i <= 10; i += 1) await page.mouse.move(b.x + b.width / 2, b.y + 14 + i * 30);
          await page.mouse.up();
        },
      ]);
    }
    for (const [text, attempt] of attempts) {
      await open(page, story('浮层-弹层--未保存的面板'), 'light');
      await settle(page);
      await attempt();
      await expect(panel).toBeVisible();
      await expect(hint).toHaveText(text);
      // 下拉没关掉时面板会弹回原位，等位置停稳再做第二次，否则会按在还在移动的手柄旁边
      let last = Number.NaN;
      await expect
        .poll(async () => {
          const { y } = await box(page, '[data-slot=panel]');
          const still = Math.abs(y - last) < 0.5;
          last = y;
          return still;
        }, { intervals: [50] })
        .toBe(true);
      await attempt();
      await expect(panel).toHaveCount(0);
    }
  });

  test('未保存的面板换一种方式关闭：提示随之更新，同一种方式再做一次才关闭', async ({ page }) => {
    await open(page, story('浮层-弹层--未保存的面板'), 'light');
    await settle(page);
    const panel = page.locator('[data-slot=panel]');
    const hint = page.locator('[data-slot=panel] [role=status]');
    await page.getByRole('button', { name: '取消' }).click();
    await expect(hint).toHaveText('再点一次“取消”关闭');
    await page.keyboard.press('Escape');
    await expect(panel).toBeVisible();
    await expect(hint).toHaveText('再按一次 Esc 关闭');
    await page.mouse.click(4, 4);
    await expect(panel).toBeVisible();
    await expect(hint).toHaveText('再点一次空白处关闭');
    await page.mouse.click(4, 4);
    await expect(panel).toHaveCount(0);
  });

  test('未保存的面板按住 Esc 或回车不放只算一次，松开后再按才关闭', async ({ page }) => {
    const panel = page.locator('[data-slot=panel]');
    const hint = page.locator('[data-slot=panel] [role=status]');
    // 记下浏览器收到的自动重复按键，确认按住确实产生了重复
    const repeats = async () => page.evaluate(() => (window as Window & { repeats?: number }).repeats ?? 0);
    const watch = () =>
      page.evaluate(() => {
        const w = window as Window & { repeats?: number };
        w.repeats = 0;
        document.addEventListener('keydown', (event) => {
          if (event.repeat) w.repeats = (w.repeats ?? 0) + 1;
        }, { capture: true });
      });
    const hold = async (key: string) => {
      for (let i = 0; i < 4; i += 1) await page.keyboard.down(key);
      await page.keyboard.up(key);
    };

    await open(page, story('浮层-弹层--未保存的面板'), 'light');
    await settle(page);
    await watch();
    await hold('Escape');
    expect(await repeats()).toBeGreaterThan(0);
    await expect(panel).toBeVisible();
    await expect(hint).toHaveText('再按一次 Esc 关闭');
    await page.keyboard.press('Escape');
    await expect(panel).toHaveCount(0);

    await open(page, story('浮层-弹层--未保存的面板'), 'light');
    await settle(page);
    await watch();
    await page.getByRole('button', { name: '取消' }).focus();
    await hold('Enter');
    expect(await repeats()).toBeGreaterThan(0);
    await expect(panel).toBeVisible();
    await expect(hint).toHaveText('再点一次“取消”关闭');
    await page.keyboard.press('Enter');
    await expect(panel).toHaveCount(0);
  });

  test('四角与中间的气泡都留在可视区，箭头指向锚点', async ({ page }, info) => {
    await open(page, story('浮层-弹层--定位'), 'light');
    const size = page.viewportSize() ?? { width: 0, height: 0 };
    const side = touch(info.project.name) ? CoTokens.floating.marginSide : CoTokens.floating.marginDesktop;
    for (const name of ['左上', '右上', '左下', '右下', '居中']) {
      await page.getByRole('button', { name, exact: true }).click();
      await settle(page);
      const bubble = await box(page, '[data-slot=popover]');
      const anchor = await page.getByRole('button', { name, exact: true }).boundingBox();
      if (!anchor) throw new Error(name);
      const inset = name === '居中' ? side : 0;
      expect(bubble.x, name).toBeGreaterThanOrEqual(inset - 1);
      expect(bubble.x + bubble.width, name).toBeLessThanOrEqual(size.width - inset + 1);
      expect(bubble.y, name).toBeGreaterThanOrEqual(0);
      expect(bubble.y + bubble.height, name).toBeLessThanOrEqual(size.height + 1);
      const below = bubble.y > anchor.y;
      expect(below, `${name}翻转`).toBe(!name.endsWith('下'));
      const overlapX = Math.min(bubble.x + bubble.width, anchor.x + anchor.width) - Math.max(bubble.x, anchor.x);
      expect(overlapX, `${name}与锚点重叠`).toBeGreaterThan(8);
      await page.keyboard.press('Escape');
      await expect(page.locator('[data-slot=popover]')).toHaveCount(0);
    }
  });

  test('菜单：方向键移动、禁用项跳过、Esc 回焦点', async ({ page }) => {
    await open(page, story('浮层-弹层--默认'), 'light');
    const trigger = page.getByRole('button', { name: '更多操作' });
    await trigger.focus();
    await page.keyboard.press('Enter');
    await expect(page.getByRole('menuitem', { name: '重命名' })).toBeFocused();
    for (const name of ['移动到', '复制链接', '删除']) {
      await page.keyboard.press('ArrowDown');
      await expect(page.getByRole('menuitem', { name })).toBeFocused();
    }
    await page.keyboard.press('Escape');
    await expect(trigger).toBeFocused();
  });

  test('工具提示：悬停 500ms 后出现，触控不出现', async ({ page }, info) => {
    await open(page, story('浮层-弹层--默认'), 'light');
    const target = page.getByRole('button', { name: '搜索' });
    if (touch(info.project.name)) {
      await target.tap();
      await page.waitForTimeout(700);
      await expect(page.locator('[data-slot=tooltip]')).toHaveCount(0);
      return;
    }
    await target.hover();
    await page.waitForTimeout(250);
    await expect(page.locator('[data-slot=tooltip]')).toHaveCount(0);
    await expect(page.locator('[data-slot=tooltip]')).toBeVisible();
    await expect(page.locator('[data-slot=tooltip]')).toContainText('Ctrl+F');
  });

  test('右键菜单', async ({ page }, info) => {
    test.skip(touch(info.project.name));
    await open(page, story('浮层-弹层--右键菜单'), 'light');
    await page.getByRole('button', { name: /城市步行路线/ }).click({ button: 'right' });
    await expect(page.getByRole('menu', { name: '笔记操作' })).toBeVisible();
  });
});

test.describe('轻提示', () => {
  test('同屏最多三条，展开后间距 12', async ({ page }, info) => {
    await open(page, story('反馈-轻提示与进度--堆叠'), 'light');
    await expect(page.locator('[data-sonner-toast][data-visible=true]')).toHaveCount(CoTokens.toast.visible);
    await settle(page);
    const size = page.viewportSize() ?? { width: 0, height: 0 };
    const front = await box(page, '[data-sonner-toast][data-front=true]');
    expect(Math.abs(front.x + front.width / 2 - size.width / 2)).toBeLessThan(1.5);
    expect(front.x).toBeGreaterThanOrEqual(CoTokens.toast.marginH - 1);
    expect(front.width).toBeLessThanOrEqual(CoTokens.toast.maxWidth + 1);
    test.skip(touch(info.project.name));
    await page.locator('[data-sonner-toast][data-front=true]').hover();
    await page.waitForTimeout(900);
    const ys = await page.locator('[data-sonner-toast][data-visible=true]').evaluateAll((els) => els.map((el) => el.getBoundingClientRect()).sort((a, b) => a.top - b.top).map((b) => [b.top, b.bottom]));
    const gap = (ys[1]?.[0] ?? 0) - (ys[0]?.[1] ?? 0);
    expect(Math.abs(gap - CoTokens.toast.gap)).toBeLessThan(1.5);
  });

  test('进行中切换到成功与失败，同一条原位更新', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--默认'), 'light');
    await page.getByRole('button', { name: '同步成功' }).click();
    await expect(page.getByText('正在同步…')).toBeVisible();
    await expect(page.getByText('已同步')).toBeVisible();
    await expect(page.locator('[data-sonner-toast]')).toHaveCount(1);
    await page.getByRole('button', { name: '同步失败' }).click();
    await expect(page.getByText('同步失败，请稍后重试')).toBeVisible();
  });

  test('滑动关闭', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--选中'), 'light');
    const item = page.locator('[data-sonner-toast]');
    await expect(item).toBeVisible();
    await settle(page);
    const b = await item.boundingBox();
    if (!b) throw new Error('轻提示不可见');
    const from = { x: b.x + 30, y: b.y + b.height / 2 };
    await page.mouse.move(from.x, from.y);
    await page.mouse.down();
    for (let i = 1; i <= 8; i += 1) await page.mouse.move(from.x + i * 12, from.y);
    await page.mouse.up();
    await expect(item).toHaveCount(0);
  });

  test('被挤出前三条的提示不计时，补位后仍能读到并使用操作', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--默认'), 'light');
    await page.getByRole('button', { name: '带操作', exact: true }).click();
    await page.getByRole('button', { name: '常驻三条' }).click();
    const queued = page.locator('[data-sonner-toast]').filter({ hasText: '已归档 3 篇笔记' });
    await expect(queued).toHaveAttribute('data-visible', 'false');
    await page.waitForTimeout(CoTokens.toast.durationAction + 1000);
    await expect(queued).toHaveCount(1);
    await page.getByRole('button', { name: '关闭常驻' }).click();
    await expect(queued).toHaveAttribute('data-visible', 'true');
    await page.waitForTimeout(CoTokens.toast.durationAction / 2);
    await queued.getByRole('button', { name: '撤销' }).click();
    await expect(page.locator('[data-sonner-toast]').filter({ hasText: '已撤销' })).toBeVisible();
  });

  test('点掉常驻提示的操作后，补位的提示照常计时并关闭', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--默认'), 'light');
    await page.getByRole('button', { name: '普通' }).click();
    await page.getByRole('button', { name: '常驻带操作' }).click();
    const normal = page.locator('[data-sonner-toast]').filter({ hasText: '笔记已恢复至原笔记本' });
    await expect(normal).toHaveAttribute('data-visible', 'false');
    for (const name of ['三', '二', '一']) {
      await page.getByRole('button', { name: `撤销${name}` }).click();
      await page.mouse.move(2, 2);
    }
    await expect(page.locator('[data-sonner-toast]').filter({ hasText: '已归档' })).toHaveCount(0);
    await expect(normal).toHaveAttribute('data-visible', 'true');
    await expect(normal).toHaveCount(0, { timeout: CoTokens.snackBar.duration + 2000 });
  });

  test('悬停时暂停计时', async ({ page }, info) => {
    test.skip(touch(info.project.name));
    await open(page, story('反馈-轻提示与进度--默认'), 'light');
    await page.getByRole('button', { name: '成功', exact: true }).click();
    const item = page.locator('[data-sonner-toast]').filter({ hasText: '已保存' });
    await expect(item).toBeVisible();
    // 入场动画结束后再悬停，指针才停在卡片的最终位置上
    await settle(page);
    await item.hover();
    await page.waitForTimeout(CoTokens.snackBar.duration + 800);
    await expect(item).toBeVisible();
    await page.mouse.move(2, 2);
    await expect(item).toHaveCount(0);
  });

  test('进行中换成成功或失败时，指针停在原处仍暂停计时', async ({ page }, info) => {
    test.skip(touch(info.project.name));
    await open(page, story('反馈-轻提示与进度--默认'), 'light');
    for (const [button, done, stay] of [
      ['同步成功', '已同步', CoTokens.snackBar.duration],
      ['同步失败', '同步失败，请稍后重试', CoTokens.toast.durationError],
    ] as const) {
      await page.getByRole('button', { name: button }).click();
      const card = page.locator('[data-sonner-toast]');
      await expect(card.getByText('正在同步…')).toBeVisible();
      // 入场动画结束后，指针停在进行中的卡片中央，之后不再移动
      await settle(page);
      await card.hover();
      await expect(card.getByText(done)).toBeVisible();
      await page.waitForTimeout(stay + 800);
      await expect(card.getByText(done)).toBeVisible();
      await page.mouse.move(2, 2);
      await expect(card).toHaveCount(0, { timeout: stay + 2000 });
    }
  });

  test('鼠标与触摸混用：鼠标停在提示上时手指点别处仍暂停，手指轻点提示后照常到时关闭', async ({ browser }, info) => {
    test.skip(touch(info.project.name));
    // 主指针是鼠标、同时有触摸屏的电脑
    const context = await browser.newContext({ viewport: { width: 1440, height: 900 }, hasTouch: true, locale: 'zh-CN' });
    const page = await context.newPage();
    await open(page, story('反馈-轻提示与进度--默认'), 'light');
    const card = page.locator('[data-sonner-toast]');

    // 鼠标停在进行中的卡片上，换成成功后，手指点一下页面空白处：鼠标没动，仍暂停
    await page.getByRole('button', { name: '同步成功' }).click();
    await expect(card.getByText('正在同步…')).toBeVisible();
    await settle(page);
    await card.hover();
    await expect(card.getByText('已同步')).toBeVisible();
    await page.touchscreen.tap(1400, 120);
    await page.waitForTimeout(CoTokens.snackBar.duration + 800);
    await expect(card.getByText('已同步')).toBeVisible();
    await page.mouse.move(2, 2);
    await expect(card).toHaveCount(0, { timeout: CoTokens.snackBar.duration + 2000 });

    // 用鼠标弹出普通提示，再用手指轻点它：松手后照常计时
    await page.getByRole('button', { name: '普通' }).click();
    const normal = card.filter({ hasText: '笔记已恢复至原笔记本' });
    const b = await normal.boundingBox();
    if (!b) throw new Error('轻提示不可见');
    await page.touchscreen.tap(b.x + b.width / 2, b.y + b.height / 2);
    await expect(normal).toHaveCount(0, { timeout: CoTokens.snackBar.duration + 2000 });
    await context.close();
  });

  test('两根手指：按住提示的手指没抬起时一直暂停，另一根手指按下、抬起都不影响', async ({ page }, info) => {
    test.skip(info.project.name !== 'phone');
    await open(page, story('反馈-轻提示与进度--默认'), 'light');
    await page.getByRole('button', { name: '普通' }).click();
    const normal = page.locator('[data-sonner-toast]').filter({ hasText: '笔记已恢复至原笔记本' });
    await expect(normal).toBeVisible();
    // 等入场动画结束再量位置，手指才按在提示上
    await settle(page);
    const b = await normal.boundingBox();
    if (!b) throw new Error('轻提示不可见');
    const on = { x: b.x + b.width / 2, y: b.y + b.height / 2, id: 1 };
    // 提示上方的空白处
    const off = { x: 20, y: b.y - 200, id: 2 };
    const cdp = await page.context().newCDPSession(page);
    await cdp.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [on] });
    await cdp.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [on, off] });
    await page.waitForTimeout(CoTokens.snackBar.duration + 800);
    await expect(normal).toBeVisible();
    // touchEnd 列出要抬起的手指：先只抬起空白处的那根
    await cdp.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [off] });
    await page.waitForTimeout(CoTokens.snackBar.duration + 800);
    await expect(normal).toBeVisible();
    await cdp.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [on] });
    await expect(normal).toHaveCount(0, { timeout: CoTokens.snackBar.duration + 2000 });
  });

  test('同一帧到期时，被前一条的回调关闭的提示不再执行自动关闭回调', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Api = { show: (message: string, options: { id: string; duration: number; onAutoClose: () => void }) => void; dismiss: (id: string) => void };
    await page.waitForFunction(() => 'coToast' in window);
    const calls = await page.evaluate(async () => {
      const api = (window as unknown as { coToast: Api }).coToast;
      const log: string[] = [];
      // b 先打开、a 后打开：a 在堆叠最前面，两条同时到期时先处理 a
      api.show('第二条', { id: 'b', duration: 900, onAutoClose: () => log.push('b') });
      api.show('第一条', {
        id: 'a',
        duration: 900,
        onAutoClose: () => {
          log.push('a');
          api.dismiss('b');
        },
      });
      await new Promise((done) => setTimeout(done, 2000));
      return log;
    });
    expect(calls).toEqual(['a']);
  });

  test('数字与字符串同值的 id 各算各的：排在前三条之后的不计时，补位后才开始', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Api = { show: (message: string, options: { id: string | number; duration: number; onAutoClose?: () => void }) => void; dismiss: (id: string | number) => void };
    await page.waitForFunction(() => 'coToast' in window);
    await page.evaluate(() => {
      const api = (window as unknown as { coToast: Api }).coToast;
      const log: string[] = [];
      (window as unknown as { coLog: string[] }).coLog = log;
      // 堆叠从前到后：字符串 "1"、常驻三、常驻二、数字 1
      api.show('数字 id 的提示', { id: 1, duration: 800, onAutoClose: () => log.push('数字') });
      for (const name of ['二', '三']) api.show(`常驻${name}`, { id: `p${name}`, duration: Number.POSITIVE_INFINITY });
      api.show('字符串 id 的常驻提示', { id: '1', duration: Number.POSITIVE_INFINITY });
    });
    const log = () => page.evaluate(() => (window as unknown as { coLog: string[] }).coLog);
    const hidden = page.locator('[data-sonner-toast]').filter({ hasText: '数字 id 的提示' });
    await expect(hidden).toHaveAttribute('data-visible', 'false');
    await page.waitForTimeout(800 + 1000);
    await expect(hidden).toHaveAttribute('data-visible', 'false');
    expect(await log()).toEqual([]);
    // 关掉字符串 "1" 只关它自己，数字 1 补位后开始计时
    await page.evaluate(() => (window as unknown as { coToast: Api }).coToast.dismiss('1'));
    await expect(page.locator('[data-sonner-toast]').filter({ hasText: '字符串 id 的常驻提示' })).toHaveCount(0);
    await expect(hidden).toHaveAttribute('data-visible', 'true');
    await expect(hidden).toHaveCount(0, { timeout: 800 + 2000 });
    expect(await log()).toEqual(['数字']);
  });

  test('操作按钮的回调卸载容器或抛出异常时，提示照样关闭，回调只执行一次', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Action = { label: string; onClick: () => void };
    type Api = { show: (message: string, options: { id: string; duration: number; action: Action }) => void; dismiss: (id?: string) => void };
    type Mount = (mounted: boolean) => void;
    await page.waitForFunction(() => 'coToast' in window && 'coToaster' in window);
    const errors: string[] = [];
    page.on('pageerror', (error) => errors.push(error.message));
    await page.evaluate(() => {
      (window as unknown as { coLog: string[] }).coLog = [];
    });
    const log = () => page.evaluate(() => (window as unknown as { coLog: string[] }).coLog);
    const cards = page.locator('[data-sonner-toast]');

    // 操作回调里卸载容器，之后重新挂载：旧提示不再出现
    await page.evaluate(() =>
      (window as unknown as { coToast: Api }).coToast.show('卸载容器的提示', {
        id: 'unmount',
        duration: Number.POSITIVE_INFINITY,
        action: {
          label: '卸载',
          onClick: () => {
            (window as unknown as { coLog: string[] }).coLog.push('卸载');
            (window as unknown as { coToaster: Mount }).coToaster(false);
          },
        },
      }),
    );
    await cards.getByRole('button', { name: '卸载' }).click();
    await expect(cards).toHaveCount(0);
    await page.evaluate(() => (window as unknown as { coToaster: Mount }).coToaster(true));
    await page.evaluate(() => new Promise((done) => setTimeout(done, 800)));
    await expect(cards).toHaveCount(0);
    expect(await log()).toEqual(['卸载']);

    // 操作回调抛出异常：异常照常上报，卡片关闭
    await page.evaluate(() =>
      (window as unknown as { coToast: Api }).coToast.show('回调出错的提示', {
        id: 'throw',
        duration: Number.POSITIVE_INFINITY,
        action: {
          label: '出错',
          onClick: () => {
            (window as unknown as { coLog: string[] }).coLog.push('出错');
            throw new Error('操作回调出错');
          },
        },
      }),
    );
    await cards.getByRole('button', { name: '出错' }).click();
    await expect.poll(() => errors).toEqual(['操作回调出错']);
    await expect(cards).toHaveCount(0);
    expect(await log()).toEqual(['卸载', '出错']);
  });

  test('自动生成的 id 跳过调用方正在使用的 id', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Api = { show: (message: string, options: { id?: string; duration: number }) => string | number; dismiss: (id: string | number) => void };
    await page.waitForFunction(() => 'coToast' in window);
    const ids = await page.evaluate(() => {
      const api = (window as unknown as { coToast: Api }).coToast;
      // 新页面上自动生成的 id 从 co-toast-1 开始
      const taken = ['co-toast-1', 'co-toast-2'];
      for (const id of taken) api.show(`显式 ${id}`, { id, duration: Number.POSITIVE_INFINITY });
      return { taken, auto: api.show('自动 id 的提示', { duration: Number.POSITIVE_INFINITY }) };
    });
    expect(ids.taken).not.toContain(ids.auto);
    const cards = page.locator('[data-sonner-toast]');
    await expect(cards).toHaveCount(3);
    await page.evaluate((id) => (window as unknown as { coToast: Api }).coToast.dismiss(id), ids.auto);
    await expect(cards.filter({ hasText: '自动 id 的提示' })).toHaveCount(0);
    await expect(cards).toHaveCount(2);
    await page.evaluate(() => (window as unknown as { coToast: Api }).coToast.dismiss('co-toast-1'));
    await expect(cards).toHaveCount(1);
    await expect(cards).toContainText('显式 co-toast-2');
  });

  test('进行中提示被关闭后，原操作的结果不再显示，也不替换之后用同一 id 打开的提示', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Text = { loading: string; success: string; error: string };
    type Api = {
      promise: <R>(work: Promise<R>, text: Text) => Promise<R>;
      show: (message: string, options: { id: string; duration: number }) => void;
      dismiss: (id?: string) => void;
    };
    type Run = { finish: (ok: boolean) => void; result: Promise<string> };
    await page.waitForFunction(() => 'coToast' in window);
    const cards = page.locator('[data-sonner-toast]');
    // 打开进行中提示；finish 决定原操作成功还是失败，result 是 toast.promise 交还的结果
    const start = (name: string) =>
      page.evaluate((name) => {
        const api = (window as unknown as { coToast: Api }).coToast;
        let finish: (ok: boolean) => void = () => undefined;
        const work = new Promise<string>((resolve, reject) => {
          finish = (ok) => (ok ? resolve(`${name}的值`) : reject(new Error(`${name}的错误`)));
        });
        const result = api.promise(work, { loading: `${name}进行中`, success: `${name}成功`, error: `${name}失败` }).then(
          (value) => `值：${value}`,
          (error: Error) => `错误：${error.message}`,
        );
        (window as unknown as { coRun: Run }).coRun = { finish, result };
      }, name);
    const finish = (ok: boolean) =>
      page.evaluate(async (ok) => {
        const run = (window as unknown as { coRun: Run }).coRun;
        run.finish(ok);
        return run.result;
      }, ok);

    for (const [name, ok, settled] of [
      ['第一次', true, '值：第一次的值'],
      ['第二次', false, '错误：第二次的错误'],
    ] as const) {
      await start(name);
      await expect(cards.filter({ hasText: `${name}进行中` })).toBeVisible();
      await page.evaluate(() => (window as unknown as { coToast: Api }).coToast.dismiss());
      await expect(cards).toHaveCount(0);
      expect(await finish(ok)).toBe(settled);
      await page.evaluate(() => new Promise((done) => setTimeout(done, 600)));
      await expect(cards).toHaveCount(0);
    }

    // 关闭后，用前面所有可能的自动 id 打开常驻提示，其中一条和进行中提示的 id 相同
    await start('第三次');
    await expect(cards.filter({ hasText: '第三次进行中' })).toBeVisible();
    await page.evaluate(() => (window as unknown as { coToast: Api }).coToast.dismiss());
    await expect(cards).toHaveCount(0);
    await page.evaluate(() => {
      const api = (window as unknown as { coToast: Api }).coToast;
      for (let i = 1; i <= 10; i += 1) api.show(`常驻 ${i}`, { id: `co-toast-${i}`, duration: Number.POSITIVE_INFINITY });
    });
    await expect(cards).toHaveCount(10);
    expect(await finish(true)).toBe('值：第三次的值');
    await page.evaluate(() => new Promise((done) => setTimeout(done, 600)));
    await expect(cards).toHaveCount(10);
    await expect(cards.filter({ hasText: '第三次成功' })).toHaveCount(0);
    await expect(cards.filter({ hasText: '常驻' })).toHaveCount(10);
  });

  test('快速双击操作按钮，操作只执行一次，第一次出错也一样', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Api = { show: (message: string, options: { id: string; duration: number; action: { label: string; onClick: () => void } }) => void };
    await page.waitForFunction(() => 'coToast' in window);
    const errors: string[] = [];
    page.on('pageerror', (error) => errors.push(error.message));
    await page.evaluate(() => {
      const log: string[] = [];
      (window as unknown as { coLog: string[] }).coLog = log;
      (window as unknown as { coToast: Api }).coToast.show('双击的提示', {
        id: 'twice',
        duration: Number.POSITIVE_INFINITY,
        action: {
          label: '执行',
          onClick: () => {
            log.push('执行');
            throw new Error('操作出错');
          },
        },
      });
    });
    const cards = page.locator('[data-sonner-toast]');
    await cards.getByRole('button', { name: '执行' }).dblclick();
    await expect(cards).toHaveCount(0);
    expect(await page.evaluate(() => (window as unknown as { coLog: string[] }).coLog)).toEqual(['执行']);
    expect(errors).toEqual(['操作出错']);
  });

  test('滑走时 onDismiss 卸载容器或抛出异常，提示照样关闭，回调只执行一次', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Api = { show: (message: string, options: { id: string; duration: number; onDismiss: () => void }) => void };
    type Mount = (mounted: boolean) => void;
    await page.waitForFunction(() => 'coToast' in window && 'coToaster' in window);
    const errors: string[] = [];
    page.on('pageerror', (error) => errors.push(error.message));
    await page.evaluate(() => {
      (window as unknown as { coLog: string[] }).coLog = [];
    });
    const log = () => page.evaluate(() => (window as unknown as { coLog: string[] }).coLog);
    const cards = page.locator('[data-sonner-toast]');
    const swipe = async () => {
      await expect(cards).toBeVisible();
      await settle(page);
      const b = await cards.boundingBox();
      if (!b) throw new Error('轻提示不可见');
      const from = { x: b.x + 30, y: b.y + b.height / 2 };
      await page.mouse.move(from.x, from.y);
      await page.mouse.down();
      for (let i = 1; i <= 8; i += 1) await page.mouse.move(from.x + i * 12, from.y);
      await page.mouse.up();
      await page.mouse.move(2, 2);
    };

    // onDismiss 里卸载容器，之后重新挂载：旧提示不再出现
    await page.evaluate(() =>
      (window as unknown as { coToast: Api }).coToast.show('滑走后卸载的提示', {
        id: 'unmount',
        duration: 1200,
        onDismiss: () => {
          (window as unknown as { coLog: string[] }).coLog.push('卸载');
          (window as unknown as { coToaster: Mount }).coToaster(false);
        },
      }),
    );
    await swipe();
    await expect(cards).toHaveCount(0);
    await page.evaluate(() => (window as unknown as { coToaster: Mount }).coToaster(true));
    await page.evaluate(() => new Promise((done) => setTimeout(done, 800)));
    await expect(cards).toHaveCount(0);
    expect(await log()).toEqual(['卸载']);

    // onDismiss 抛出异常：异常照常上报，卡片关闭
    await page.evaluate(() =>
      (window as unknown as { coToast: Api }).coToast.show('滑走后出错的提示', {
        id: 'throw',
        duration: 1200,
        onDismiss: () => {
          (window as unknown as { coLog: string[] }).coLog.push('出错');
          throw new Error('关闭回调出错');
        },
      }),
    );
    await swipe();
    await expect.poll(() => errors).toEqual(['关闭回调出错']);
    await expect(cards).toHaveCount(0);
    await page.evaluate(() => new Promise((done) => setTimeout(done, 800)));
    expect(await log()).toEqual(['卸载', '出错']);
    expect(errors).toEqual(['关闭回调出错']);
  });

  test('程序关闭的 onDismiss 不依赖容器挂载，回调出错时页面和其他提示照常可用', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Api = { show: (message: string, options: { id: string; duration: number; onDismiss?: (t: { id: string | number }) => void }) => void; dismiss: (id?: string) => void };
    type Mount = (mounted: boolean) => void;
    await page.waitForFunction(() => 'coToast' in window && 'coToaster' in window);
    const errors: string[] = [];
    page.on('pageerror', (error) => errors.push(error.message));
    await page.evaluate(() => {
      (window as unknown as { coLog: string[] }).coLog = [];
    });
    const log = () => page.evaluate(() => (window as unknown as { coLog: string[] }).coLog);
    const wait = (ms: number) => page.evaluate((ms) => new Promise((done) => setTimeout(done, ms)), ms);
    const cards = page.locator('[data-sonner-toast]');

    // 关闭后在同一轮里卸载容器：回调照常执行一次，参数里是公开 id
    await page.evaluate(() =>
      (window as unknown as { coToast: Api }).coToast.show('同时卸载的提示', {
        id: 'same-turn',
        duration: Number.POSITIVE_INFINITY,
        onDismiss: (t) => (window as unknown as { coLog: string[] }).coLog.push(`同时卸载 ${String(t.id)}`),
      }),
    );
    await expect(cards).toHaveCount(1);
    await page.evaluate(() => {
      (window as unknown as { coToast: Api }).coToast.dismiss('same-turn');
      (window as unknown as { coToaster: Mount }).coToaster(false);
    });
    await wait(300);
    expect(await log()).toEqual(['同时卸载 same-turn']);

    // 容器没挂载时打开再关闭：回调照常执行一次
    await page.evaluate(() => {
      const api = (window as unknown as { coToast: Api }).coToast;
      api.show('未挂载时的提示', {
        id: 'unmounted',
        duration: Number.POSITIVE_INFINITY,
        onDismiss: (t) => (window as unknown as { coLog: string[] }).coLog.push(`未挂载 ${String(t.id)}`),
      });
      api.dismiss('unmounted');
    });
    await wait(300);
    await page.evaluate(() => (window as unknown as { coToaster: Mount }).coToaster(true));
    await wait(800);
    await expect(cards).toHaveCount(0);
    expect(await log()).toEqual(['同时卸载 same-turn', '未挂载 unmounted']);

    // 回调抛出异常：异常照常上报，故事页面和另一条提示都还在
    await page.evaluate(() => {
      const api = (window as unknown as { coToast: Api }).coToast;
      api.show('另一条提示', { id: 'other', duration: Number.POSITIVE_INFINITY });
      api.show('回调出错的提示', {
        id: 'throw',
        duration: Number.POSITIVE_INFINITY,
        onDismiss: () => {
          throw new Error('关闭回调出错');
        },
      });
    });
    await expect(cards).toHaveCount(2);
    await page.evaluate(() => (window as unknown as { coToast: Api }).coToast.dismiss('throw'));
    await expect.poll(() => errors).toEqual(['关闭回调出错']);
    await wait(800);
    await expect(cards).toHaveCount(1);
    await expect(cards).toContainText('另一条提示');
    await expect(page.locator('#storybook-root [data-sonner-toaster]')).toHaveCount(1);
    await page.evaluate(() => (window as unknown as { coToast: Api }).coToast.dismiss('other'));
    await expect(cards).toHaveCount(0);
    expect(errors).toEqual(['关闭回调出错']);
  });

  test('onDismiss 的参数与实际显示的一致，同 id 更新时省略回调就不再调用之前的', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Seen = { id: string | number; title?: unknown; type?: string; dismissible?: boolean; description?: unknown };
    type Options = { id: string; duration?: number; description?: string; onDismiss?: (t: Seen) => void };
    type Show = (message: string, options: Options) => void;
    type Api = { show: Show; success: Show; error: Show; loading: Show; dismiss: (id?: string) => void };
    type Mount = (mounted: boolean) => void;
    await page.waitForFunction(() => 'coToast' in window && 'coToaster' in window);
    const seen = () =>
      page.evaluate(async () => {
        await new Promise((done) => setTimeout(done, 300));
        return (window as unknown as { coSeen: Seen[] }).coSeen;
      });
    // 每次检查前清空记录；回调只记下参数里与显示有关的字段
    const reset = () =>
      page.evaluate(() => {
        (window as unknown as { coSeen: Seen[] }).coSeen = [];
      });

    for (const mounted of [true, false]) {
      await page.evaluate((mounted) => (window as unknown as { coToaster: Mount }).coToaster(mounted), mounted);
      await reset();
      await page.evaluate(() => {
        const api = (window as unknown as { coToast: Api }).coToast;
        const keep = (t: Seen) =>
          (window as unknown as { coSeen: Seen[] }).coSeen.push({ id: t.id, title: t.title, type: t.type, dismissible: t.dismissible, description: t.description });
        api.error('failure', { id: 'error', duration: Number.POSITIVE_INFINITY, onDismiss: keep });
        api.success('done', { id: 'success', duration: Number.POSITIVE_INFINITY, onDismiss: keep });
        api.loading('working', { id: 'loading', onDismiss: keep });
        // 原位更新时省略说明：卡片上仍显示原来的说明
        api.show('第一版', { id: 'kept', duration: Number.POSITIVE_INFINITY, description: '原来的说明', onDismiss: keep });
        api.show('第二版', { id: 'kept', duration: Number.POSITIVE_INFINITY, onDismiss: keep });
        for (const id of ['error', 'success', 'loading', 'kept']) api.dismiss(id);
      });
      expect(await seen()).toEqual([
        { id: 'error', title: 'failure', type: 'error', dismissible: true },
        { id: 'success', title: 'done', type: 'success', dismissible: true },
        { id: 'loading', title: 'working', type: 'loading', dismissible: true },
        { id: 'kept', title: '第二版', dismissible: true, description: '原来的说明' },
      ]);
    }

    // 同 id 更新时省略 onDismiss：关闭时不再调用之前的回调
    await page.evaluate(() => (window as unknown as { coToaster: Mount }).coToaster(true));
    await reset();
    await page.evaluate(() => {
      const api = (window as unknown as { coToast: Api }).coToast;
      api.show('带回调', {
        id: 'replaced',
        duration: Number.POSITIVE_INFINITY,
        onDismiss: (t) => (window as unknown as { coSeen: Seen[] }).coSeen.push({ id: t.id, title: t.title }),
      });
      api.success('不带回调', { id: 'replaced', duration: Number.POSITIVE_INFINITY });
      api.dismiss('replaced');
    });
    expect(await seen()).toEqual([]);
    await expect(page.locator('[data-sonner-toast]')).toHaveCount(0);
  });

  test('结果文案回调出错或关闭了提示时，原操作的结果照常交还，提示不再显示', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Text = { loading: string; success: string | (() => string); error: string | (() => string) };
    type Api = { promise: <R>(work: Promise<R>, text: Text) => Promise<R>; dismiss: (id?: string) => void };
    await page.waitForFunction(() => 'coToast' in window);
    const errors: string[] = [];
    page.on('pageerror', (error) => errors.push(error.message));
    const cards = page.locator('[data-sonner-toast]');
    const run = (ok: boolean, mode: 'throw' | 'dismiss') =>
      page.evaluate(
        ([ok, mode]) => {
          const api = (window as unknown as { coToast: Api }).coToast;
          const word = ok ? '成功' : '失败';
          const label = () => {
            if (mode === 'throw') throw new Error(`${word}文案出错`);
            api.dismiss();
            return `${word}的结果`;
          };
          const work = ok ? Promise.resolve('原来的值') : Promise.reject(new Error('原来的错误'));
          return api.promise(work, { loading: '进行中', success: label, error: label }).then(
            (value) => `值：${value}`,
            (error: Error) => `错误：${error.message}`,
          );
        },
        [ok, mode] as const,
      );

    for (const [ok, settled] of [
      [true, '值：原来的值'],
      [false, '错误：原来的错误'],
    ] as const) {
      const word = ok ? '成功' : '失败';
      // 文案回调抛出异常：结果照常交还，异常照常上报，进行中的一条关闭
      expect(await run(ok, 'throw')).toBe(settled);
      await expect.poll(() => errors).toContain(`${word}文案出错`);
      await expect(cards).toHaveCount(0);
      // 文案回调里关闭了提示：结果照常交还，不显示结果提示
      expect(await run(ok, 'dismiss')).toBe(settled);
      await page.evaluate(() => new Promise((done) => setTimeout(done, 600)));
      await expect(cards.filter({ hasText: `${word}的结果` })).toHaveCount(0);
      await expect(cards).toHaveCount(0);
    }
    expect(errors).toEqual(['成功文案出错', '失败文案出错']);
  });

  test('任意字符串都可以作 id，不影响其他提示计时', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Api = { show: (message: string, options: { id: string; duration: number; onAutoClose: () => void }) => void };
    await page.waitForFunction(() => 'coToast' in window);
    const errors: string[] = [];
    page.on('pageerror', (error) => errors.push(error.message));
    const calls = await page.evaluate(async () => {
      const api = (window as unknown as { coToast: Api }).coToast;
      const log: string[] = [];
      // 单独的代理项、空白与 CSS 选择器里的特殊字符、空字符串
      for (const [name, id] of [
        ['代理项', '🔔'.slice(0, 1)],
        ['特殊字符', 'a b"].c#d'],
        ['空字符串', ''],
        ['普通', 'normal'],
      ] as const) {
        api.show(`${name}的提示`, { id, duration: 600, onAutoClose: () => log.push(name) });
      }
      await new Promise((done) => setTimeout(done, 2000));
      return log.sort();
    });
    expect(calls).toEqual(['代理项', '普通', '特殊字符', '空字符串'].sort());
    await expect(page.locator('[data-sonner-toast]')).toHaveCount(0);
    expect(errors).toEqual([]);
  });

  test('关闭后用相同 id 重新打开：作为新的一条显示并照常计时，旧卡片退场不带走它', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Options = { id: string; duration: number; onAutoClose?: () => void; onDismiss?: () => void };
    type Api = { show: (message: string, options: Options) => void; dismiss: (id: string) => void };
    await page.waitForFunction(() => 'coToast' in window);
    await page.evaluate(() => {
      (window as unknown as { coLog: string[] }).coLog = [];
    });
    const log = () => page.evaluate(() => (window as unknown as { coLog: string[] }).coLog);
    const live = (text: string) => page.locator('[data-sonner-toast]:not([data-removed="true"])').filter({ hasText: text });
    const removed = page.locator('[data-sonner-toast][data-removed="true"]');

    // 同一调用里先关闭再打开
    await page.evaluate(() => {
      const api = (window as unknown as { coToast: Api }).coToast;
      const log = (window as unknown as { coLog: string[] }).coLog;
      api.show('旧提示一', { id: 'r', duration: Number.POSITIVE_INFINITY });
      api.dismiss('r');
      api.show('新提示一', { id: 'r', duration: 1000, onAutoClose: () => log.push('一') });
    });
    await expect(live('新提示一')).toBeVisible();
    await expect(live('新提示一')).toHaveCount(0, { timeout: 1000 + 2000 });
    await expect(page.locator('[data-sonner-toast]')).toHaveCount(0);

    // 旧卡片已开始退场时再打开
    await page.evaluate(() => (window as unknown as { coToast: Api }).coToast.show('旧提示二', { id: 'r', duration: Number.POSITIVE_INFINITY }));
    await expect(live('旧提示二')).toBeVisible();
    await settle(page);
    const exiting = await page.evaluate(async () => {
      const api = (window as unknown as { coToast: Api }).coToast;
      const log = (window as unknown as { coLog: string[] }).coLog;
      api.dismiss('r');
      // 逐帧等到旧卡片带上 data-removed，在它退场途中打开
      while (document.querySelector('[data-sonner-toast][data-removed="true"]') === null) await new Promise((done) => requestAnimationFrame(done));
      api.show('新提示二', { id: 'r', duration: 1000, onAutoClose: () => log.push('二') });
      return document.querySelector('[data-sonner-toast][data-removed="true"]')?.textContent;
    });
    expect(exiting).toContain('旧提示二');
    await expect(live('新提示二')).toBeVisible();
    // 旧卡片退场结束后新提示仍在
    await expect(removed).toHaveCount(0);
    await expect(page.locator('[data-sonner-toast]').filter({ hasText: '旧提示二' })).toHaveCount(0);
    await expect(live('新提示二')).toBeVisible();
    await expect(live('新提示二')).toHaveCount(0, { timeout: 1000 + 2000 });

    // 在旧提示的 onDismiss 里打开
    await page.evaluate(() => {
      const api = (window as unknown as { coToast: Api }).coToast;
      const log = (window as unknown as { coLog: string[] }).coLog;
      api.show('旧提示三', {
        id: 'r',
        duration: Number.POSITIVE_INFINITY,
        onDismiss: () => api.show('新提示三', { id: 'r', duration: 1000, onAutoClose: () => log.push('三') }),
      });
    });
    await expect(live('旧提示三')).toBeVisible();
    await page.evaluate(() => (window as unknown as { coToast: Api }).coToast.dismiss('r'));
    await expect(live('新提示三')).toBeVisible();
    await expect(page.locator('[data-sonner-toast]').filter({ hasText: '旧提示三' })).toHaveCount(0);
    await expect(live('新提示三')).toBeVisible();
    await expect(live('新提示三')).toHaveCount(0, { timeout: 1000 + 2000 });

    expect(await log()).toEqual(['一', '二', '三']);
  });

  test('手指按住提示时卸载容器，重新挂载后提示照常计时', async ({ page }, info) => {
    test.skip(info.project.name !== 'phone');
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Api = { show: (message: string, options: { id: string; duration: number }) => void; dismiss: (id: string) => void };
    type Mount = (mounted: boolean) => void;
    await page.waitForFunction(() => 'coToast' in window && 'coToaster' in window);
    await page.evaluate(() => (window as unknown as { coToast: Api }).coToast.show('按住的提示', { id: 'held', duration: Number.POSITIVE_INFINITY }));
    const held = page.locator('[data-sonner-toast]').filter({ hasText: '按住的提示' });
    await expect(held).toBeVisible();
    await settle(page);
    const b = await held.boundingBox();
    if (!b) throw new Error('轻提示不可见');
    const finger = { x: b.x + b.width / 2, y: b.y + b.height / 2, id: 1 };
    const cdp = await page.context().newCDPSession(page);
    await cdp.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [finger] });
    await page.evaluate(() => (window as unknown as { coToaster: Mount }).coToaster(false));
    await expect(held).toHaveCount(0);
    // 容器已卸载，抬起事件没有人接收
    await cdp.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [finger] });
    await page.evaluate(() => {
      (window as unknown as { coToaster: Mount }).coToaster(true);
      (window as unknown as { coToast: Api }).coToast.dismiss('held');
    });
    await page.evaluate(() => (window as unknown as { coToast: Api }).coToast.show('重新挂载后的提示', { id: 'next', duration: 900 }));
    const next = page.locator('[data-sonner-toast]').filter({ hasText: '重新挂载后的提示' });
    await expect(next).toBeVisible();
    await expect(next).toHaveCount(0, { timeout: 900 + 2000 });
  });

  test('自动关闭回调抛出异常时照常上报，之后的提示继续计时', async ({ page }) => {
    await open(page, story('反馈-轻提示与进度--程序调用'), 'light');
    type Api = { show: (message: string, options: { id: string; duration: number; onAutoClose: () => void }) => void };
    await page.waitForFunction(() => 'coToast' in window);
    const errors: string[] = [];
    page.on('pageerror', (error) => errors.push(error.message));
    await page.evaluate(() =>
      (window as unknown as { coToast: Api }).coToast.show('回调出错的提示', {
        id: 'broken',
        duration: 300,
        onAutoClose: () => {
          throw new Error('自动关闭回调出错');
        },
      }),
    );
    await expect.poll(() => errors).toEqual(['自动关闭回调出错']);
    const calls = await page.evaluate(async () => {
      const log: string[] = [];
      (window as unknown as { coToast: Api }).coToast.show('之后的提示', { id: 'c', duration: 450, onAutoClose: () => log.push('c') });
      await new Promise((done) => setTimeout(done, 1500));
      return log;
    });
    expect(calls).toEqual(['c']);
    await expect(page.locator('[data-sonner-toast]')).toHaveCount(0);
  });

  test('避让悬浮底栏', async ({ page }, info) => {
    test.skip(info.project.name !== 'phone');
    await open(page, story('布局-应用骨架--默认'), 'light');
    await page.getByRole('button', { name: '新建笔记' }).click();
    const item = page.locator('[data-sonner-toast]').filter({ hasText: '已新建笔记' });
    await expect(item).toBeVisible();
    await settle(page);
    const toast = await item.boundingBox();
    const bar = await box(page, '[data-slot=floating-nav-bar]');
    expect((toast?.y ?? 0) + (toast?.height ?? 0)).toBeLessThanOrEqual(bar.y - 8);
  });
});

test.describe('拖拽排序', () => {
  const order = (page: Page) => page.locator('[data-slot=sortable-row] .text-d-title').allTextContents();

  test('指针拖动手柄', async ({ page }) => {
    await open(page, story('数据-图表与排序--排序'), 'light');
    const handle = await page.getByRole('button', { name: '拖动排序：城市步行路线' }).boundingBox();
    const target = await page.getByRole('button', { name: '拖动排序：周末书单' }).boundingBox();
    if (!handle || !target) throw new Error('手柄不可见');
    const x = handle.x + handle.width / 2;
    const y = handle.y + handle.height / 2;
    await page.mouse.move(x, y);
    await page.mouse.down();
    for (let i = 1; i <= 12; i += 1) {
      await page.mouse.move(x, y + ((target.y + target.height / 2 + 4 - y) * i) / 12);
      await page.waitForTimeout(20);
    }
    await expect(page.locator('[data-dragging]').first()).toBeVisible();
    await page.mouse.up();
    await expect.poll(async () => (await order(page)).indexOf('城市步行路线')).toBe(2);
  });

  test('手柄按下即提起', async ({ page }) => {
    await open(page, story('数据-图表与排序--排序'), 'light');
    const handle = await box(page, '[aria-label="拖动排序：城市步行路线"]');
    await page.mouse.move(handle.x + handle.width / 2, handle.y + handle.height / 2);
    await page.mouse.down();
    await expect(page.locator('[data-dragging]').first()).toBeVisible();
    await page.mouse.up();
    await expect(page.locator('[data-dragging]')).toHaveCount(0);
  });

  test('鼠标拖动行正文，行内按钮照常点击', async ({ page }) => {
    await open(page, story('数据-图表与排序--排序'), 'light');
    const text = await box(page, '[data-slot=sortable-row]:has-text("城市步行路线") .text-d-title');
    const target = await box(page, '[data-slot=sortable-row]:has-text("周末书单")');
    const x = text.x + 20;
    const y = text.y + text.height / 2;
    await page.mouse.move(x, y);
    await page.mouse.down();
    for (let i = 1; i <= 12; i += 1) {
      await page.mouse.move(x, y + ((target.y + target.height / 2 + 4 - y) * i) / 12);
      await page.waitForTimeout(20);
    }
    await page.mouse.up();
    await expect.poll(async () => (await order(page)).indexOf('城市步行路线')).toBe(2);
    await page.getByRole('button', { name: '移动周末书单' }).click();
    await expect(page.getByRole('menuitem', { name: '移到最前' })).toBeVisible();
    await expect(page.locator('[data-dragging]')).toHaveCount(0);
  });

  test('触屏长按正文后移动起拖，轻扫不起拖', async ({ page }, info) => {
    test.skip(!touch(info.project.name));
    await open(page, story('数据-图表与排序--排序'), 'light');
    const cdp = await page.context().newCDPSession(page);
    const text = await box(page, '[data-slot=sortable-row]:has-text("城市步行路线") .text-d-title');
    const target = await box(page, '[data-slot=sortable-row]:has-text("周末书单")');
    const x = Math.round(text.x + 20);
    const y = Math.round(text.y + text.height / 2);
    const touchAt = (type: 'touchStart' | 'touchMove' | 'touchEnd', ty: number) =>
      cdp.send('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchEnd' ? [] : [{ x, y: ty, id: 1 }] });
    // 没有长按就移动：留给页面滚动，不起拖
    await touchAt('touchStart', y);
    for (let i = 1; i <= 6; i += 1) await touchAt('touchMove', y + i * 8);
    await touchAt('touchEnd', y);
    await expect(page.locator('[data-dragging]')).toHaveCount(0);
    expect(await order(page)).toEqual(['城市步行路线', '长跑训练', '周末书单', '咖啡冲煮记录', '旅行清单']);
    // 等上一次滑动的滚动手势结束，否则浏览器会把下一次触摸的移动直接当成滚动
    await page.waitForTimeout(1000);
    await touchAt('touchStart', y);
    await page.waitForTimeout(CoTokens.drag.longPress + 150);
    const end = Math.round(target.y + target.height / 2 + 4);
    for (let i = 1; i <= 12; i += 1) {
      await touchAt('touchMove', Math.round(y + ((end - y) * i) / 12));
      await page.waitForTimeout(20);
    }
    await expect(page.locator('[data-dragging]').first()).toBeVisible();
    await touchAt('touchEnd', end);
    await expect.poll(async () => (await order(page)).indexOf('城市步行路线')).toBe(2);
  });

  test('键盘：空格提起、方向键移动、空格放下', async ({ page }) => {
    await open(page, story('数据-图表与排序--排序'), 'light');
    await page.getByRole('button', { name: '拖动排序：城市步行路线' }).focus();
    await page.keyboard.press('Space');
    await page.waitForTimeout(300);
    await page.keyboard.press('ArrowDown');
    await page.waitForTimeout(400);
    await page.keyboard.press('Space');
    await expect.poll(async () => (await order(page))[1]).toBe('城市步行路线');
  });

  const lift = async (page: Page) => {
    await open(page, story('数据-图表与排序--排序同步更新'), 'light');
    await page.getByRole('button', { name: '拖动排序：城市步行路线' }).focus();
    await page.keyboard.press('Space');
    await page.waitForTimeout(300);
    for (let i = 0; i < 2; i += 1) {
      await page.keyboard.press('ArrowDown');
      await page.waitForTimeout(300);
    }
  };
  const sync = (page: Page, kind: 'reorder' | 'rename') => page.evaluate((detail) => window.dispatchEvent(new CustomEvent('co-sync', { detail })), kind);

  test('拖动中宿主重排：取消这次拖动，不移动任何一项', async ({ page }) => {
    await lift(page);
    await sync(page, 'reorder');
    await expect(page.locator('[data-dragging]')).toHaveCount(0);
    await page.waitForTimeout(400);
    expect(await order(page)).toEqual(['周末书单', '长跑训练', '城市步行路线']);
    await expect(page.getByRole('button', { name: '拖动排序：城市步行路线' })).toBeFocused();
    // 再按空格是一次新的提起，放下前不改变顺序
    await page.keyboard.press('Space');
    await page.keyboard.press('Escape');
    await page.waitForTimeout(400);
    expect(await order(page)).toEqual(['周末书单', '长跑训练', '城市步行路线']);
    await expect(page.getByRole('status').filter({ hasText: '列表已更新，已取消移动城市步行路线' })).toHaveCount(1);
  });

  test('拖动中宿主更新内容：放下后保留最新内容', async ({ page }) => {
    await lift(page);
    await sync(page, 'rename');
    await expect(page.getByText('周末书单（已同步）')).toBeVisible();
    await page.keyboard.press('Space');
    await expect.poll(() => order(page)).toEqual(['长跑训练', '周末书单（已同步）', '城市步行路线']);
  });

  test('键盘：Esc 取消恢复原位', async ({ page }) => {
    await open(page, story('数据-图表与排序--排序'), 'light');
    const before = await order(page);
    await page.getByRole('button', { name: '拖动排序：城市步行路线' }).focus();
    await page.keyboard.press('Space');
    await page.waitForTimeout(300);
    await page.keyboard.press('ArrowDown');
    await page.waitForTimeout(400);
    await page.keyboard.press('Escape');
    await expect.poll(() => order(page)).toEqual(before);
  });

  test('菜单移动：不用拖动也能排序，并读出新位置', async ({ page }) => {
    await open(page, story('数据-图表与排序--排序'), 'light');
    await page.getByRole('button', { name: '移动周末书单' }).focus();
    await page.keyboard.press('Enter');
    await page.getByRole('menuitem', { name: '移到最前' }).click();
    await expect.poll(async () => (await order(page))[0]).toBe('周末书单');
    await expect(page.getByRole('status').filter({ hasText: '第 1 项，共 5 项' })).toHaveCount(1);
  });

  test('拖到边缘时自动滚动', async ({ page }) => {
    await open(page, story('数据-图表与排序--长列表排序'), 'light');
    const scroller = page.getByTestId('scroller');
    const frame = await scroller.boundingBox();
    const handle = await page.getByRole('button', { name: '拖动排序：城市步行路线' }).boundingBox();
    if (!frame || !handle) throw new Error('列表不可见');
    const x = handle.x + handle.width / 2;
    await page.mouse.move(x, handle.y + handle.height / 2);
    await page.mouse.down();
    for (let i = 1; i <= 10; i += 1) {
      await page.mouse.move(x, handle.y + ((frame.y + frame.height - 6 - handle.y) * i) / 10);
      await page.waitForTimeout(20);
    }
    await expect.poll(() => scroller.evaluate((el) => el.scrollTop), { timeout: 4000 }).toBeGreaterThan(20);
    await page.mouse.up();
  });
});

test.describe('减少动态效果', () => {
  test('对话框、面板、菜单与轻提示直接到位', async ({ page }) => {
    await open(page, story('浮层-弹层--默认'), 'light', 'reduce');
    await page.getByRole('button', { name: '删除笔记' }).click();
    await page.waitForTimeout(60);
    expect(await running(page)).toBe(0);
    const scale = await page.locator('[data-slot=dialog]').evaluate((el) => getComputedStyle(el).transform);
    expect(['none', 'matrix(1, 0, 0, 1, 0, 0)']).toContain(scale);
    await page.keyboard.press('Escape');
    await page.getByRole('button', { name: '新建提醒' }).click();
    await page.waitForTimeout(60);
    expect(await running(page)).toBe(0);
  });

  test('展示效果显示终态', async ({ page }) => {
    await open(page, story('展示-首屏与展示卡片--默认'), 'light', 'reduce');
    const faded = await page.locator('[data-slot=blur-fade]').evaluateAll((els) => els.filter((el) => getComputedStyle(el).opacity !== '1').length);
    expect(faded).toBe(0);
    await open(page, story('展示-首屏与展示卡片--边框流光'), 'light', 'reduce');
    await expect(page.locator('[data-slot=border-beam]')).toHaveCount(0);
    await expect(page.locator('[data-slot=spotlight-card]').first()).toContainText('1,284');
  });

  test('图表不从零重画', async ({ page }) => {
    await open(page, story('数据-图表与排序--默认'), 'light');
    const first = await page.locator('.recharts-bar-rectangle path').first().getAttribute('d');
    await page.waitForTimeout(500);
    expect(await page.locator('.recharts-bar-rectangle path').first().getAttribute('d')).toBe(first);
  });
});

test('数字滚动停在终值', async ({ page }) => {
  await open(page, story('展示-首屏与展示卡片--展示卡片'), 'light');
  const shown = page.locator('[data-slot=number-ticker] [aria-hidden]');
  await expect(shown).toHaveText(['1,284', '96']);
  await page.waitForTimeout(400);
  await expect(shown).toHaveText(['1,284', '96']);
});

test.describe('时间输入', () => {
  const part = (page: Page, name: string) => page.getByRole('spinbutton', { name });

  test('24 小时制显示，数字输入自动进位到分钟', async ({ page }) => {
    await open(page, story('输入-表单控件--默认'), 'light');
    await expect(part(page, '提醒时间，小时')).toHaveValue('21');
    await expect(part(page, '提醒时间，分钟')).toHaveValue('30');
    await part(page, '提醒时间，小时').focus();
    await page.keyboard.type('0745');
    await expect(part(page, '提醒时间，小时')).toHaveValue('07');
    await expect(part(page, '提醒时间，分钟')).toHaveValue('45');
    await part(page, '提醒时间，小时').focus();
    await page.keyboard.type('9');
    await expect(part(page, '提醒时间，分钟')).toBeFocused();
    await expect(part(page, '提醒时间，小时')).toHaveValue('09');
    await page.keyboard.type('6');
    await expect(part(page, '提醒时间，分钟')).toHaveValue('06');
    await part(page, '提醒时间，小时').focus();
    await page.keyboard.press('Delete');
    await page.keyboard.press('Tab');
    await expect(part(page, '提醒时间，小时')).toHaveValue('09');
  });

  test('方向键增减、循环与换段', async ({ page }) => {
    await open(page, story('输入-表单控件--默认'), 'light');
    await part(page, '提醒时间，小时').focus();
    await page.keyboard.press('End');
    await expect(part(page, '提醒时间，小时')).toHaveValue('23');
    await page.keyboard.press('ArrowUp');
    await expect(part(page, '提醒时间，小时')).toHaveValue('00');
    await page.keyboard.press('ArrowRight');
    await expect(part(page, '提醒时间，分钟')).toBeFocused();
    await page.keyboard.press('ArrowDown');
    await expect(part(page, '提醒时间，分钟')).toHaveValue('29');
    await expect(part(page, '提醒时间，小时')).toHaveValue('00');
  });

  test('面板里打开滚轮：键盘、点按、滚动都能选，Esc 只关滚轮', async ({ page }) => {
    await open(page, story('浮层-弹层--面板'), 'light');
    await settle(page);
    await page.getByRole('button', { name: '选择时间' }).click();
    const hours = page.getByRole('listbox', { name: '小时' });
    await expect(hours).toBeFocused();
    await settle(page);
    const size = page.viewportSize() ?? { width: 0, height: 0 };
    const picker = await box(page, '[data-slot=time-picker]');
    expect(picker.x).toBeGreaterThanOrEqual(0);
    expect(picker.x + picker.width).toBeLessThanOrEqual(size.width);
    expect(picker.y).toBeGreaterThanOrEqual(0);
    expect(picker.y + picker.height).toBeLessThanOrEqual(size.height);
    await page.keyboard.press('ArrowDown');
    await expect(hours.getByRole('option', { name: '22' })).toHaveAttribute('aria-selected', 'true');
    await page.keyboard.press('ArrowRight');
    const minutes = page.getByRole('listbox', { name: '分钟' });
    await expect(minutes).toBeFocused();
    await minutes.getByRole('option', { name: '31' }).click();
    await expect(minutes.getByRole('option', { name: '31' })).toHaveAttribute('aria-selected', 'true');
    const b = await hours.boundingBox();
    if (!b) throw new Error('滚轮不可见');
    await page.mouse.move(b.x + b.width / 2, b.y + b.height / 2);
    await page.mouse.wheel(0, -CoTokens.picker.rowHeight * 4);
    await expect(hours.locator('[aria-selected=true]')).not.toHaveText('22');
    await expect(minutes.locator('[aria-selected=true]')).toHaveText('31');
    await page.keyboard.press('Escape');
    await expect(page.locator('[data-slot=time-picker]')).toHaveCount(0);
    await expect(page.locator('[data-slot=panel]')).toBeVisible();
    await expect(page.getByRole('button', { name: '选择时间' })).toBeFocused();
    await expect(part(page, '时间，分钟')).toHaveValue('31');
  });

  test('矮窗口里滚轮缩到可用高度以内，仍能用方向键和滚动选择', async ({ page }) => {
    await page.setViewportSize({ width: 440, height: 225 });
    await open(page, story('输入-表单控件--时间选择'), 'light');
    const hours = page.getByRole('listbox', { name: '小时' });
    await expect(hours).toBeFocused();
    await settle(page);
    const picker = await box(page, '[data-slot=time-picker]');
    expect(picker.y).toBeGreaterThanOrEqual(0);
    expect(picker.y + picker.height).toBeLessThanOrEqual(225);
    // 选中行仍在滚轮中间的选中带里
    const wheel = await hours.boundingBox();
    const selected = await hours.locator('[aria-selected=true]').boundingBox();
    if (!wheel || !selected) throw new Error('滚轮不可见');
    expect(Math.abs(selected.y + selected.height / 2 - (wheel.y + wheel.height / 2))).toBeLessThanOrEqual(1);
    await page.keyboard.press('ArrowDown');
    await expect(hours.locator('[aria-selected=true]')).toHaveText('22');
    await page.mouse.move(wheel.x + wheel.width / 2, wheel.y + wheel.height / 2);
    await page.mouse.wheel(0, CoTokens.picker.rowHeight * 2);
    await expect(hours.locator('[aria-selected=true]')).not.toHaveText('22');
  });

  test('折叠屏左半屏里的整行选择框，列表不跨到右半屏', async ({ page }) => {
    await page.setViewportSize({ width: 600, height: 800 });
    // 模拟左右两块屏：Viewport Segments API 的 window.viewport.segments
    await page.addInitScript(() => {
      Object.defineProperty(window, 'viewport', { value: { segments: [new DOMRect(0, 0, 300, 800), new DOMRect(300, 0, 300, 800)] } });
    });
    await open(page, story('输入-表单控件--空'), 'light');
    await page.getByRole('combobox', { name: '排序方式' }).click();
    const list = await box(page, '[role=listbox]');
    expect(list.x).toBeGreaterThanOrEqual(0);
    expect(list.x + list.width).toBeLessThanOrEqual(300 - CoTokens.floating.hingeGap + 0.5);
  });
});

test('校验失败保留已填内容并写明原因', async ({ page }) => {
  await open(page, story('输入-表单控件--提交校验'), 'light');
  const name = page.getByRole('textbox', { name: '名称' });
  await name.fill('周末书单与城市步行路线');
  await page.getByRole('button', { name: '保存' }).click();
  await expect(page.getByRole('alert')).toHaveText('名称最多 8 个字');
  await expect(name).toHaveValue('周末书单与城市步行路线');
  await expect(name).toHaveAttribute('aria-invalid', 'true');
});

test('报错外观都写明原因', async ({ page }) => {
  await open(page, story('输入-表单控件--报错'), 'dark');
  const missing = await page.locator('[aria-invalid=true]').evaluateAll((els) =>
    els.filter((el) => !(el.getAttribute('aria-describedby') ?? '').split(' ').some((id) => document.getElementById(id)?.textContent?.trim())).map((el) => el.getAttribute('aria-label') ?? el.id),
  );
  expect(missing).toEqual([]);
  await expect(page.getByRole('combobox', { name: '排序方式' })).not.toHaveAttribute('aria-invalid', 'true');
  await expect(page.getByRole('alert')).toHaveText(['名称不能为空', '早于当前时间，请重新选择', '未选择文件夹']);
});

test('强制颜色模式下浮层有边界', async ({ page }) => {
  await page.emulateMedia({ forcedColors: 'active' });
  await open(page, story('浮层-弹层--普通确认'), 'light');
  await page.emulateMedia({ forcedColors: 'active' });
  const width = await page.locator('[data-slot=dialog]').evaluate((el) => getComputedStyle(el).borderTopWidth);
  expect(width).toBe('1px');
});

test('每个主题色的主按钮文字与文字按钮不低于 3:1', async ({ page }) => {
  for (const theme of ['light', 'dark'] as const) {
    await open(page, story('操作-按钮--默认'), theme);
    const low = await page.evaluate((names) => {
      const parse = (value: string) => {
        const n = (value.match(/[\d.]+/g) ?? []).map(Number);
        return [n[0] ?? 0, n[1] ?? 0, n[2] ?? 0, n[3] ?? 1] as const;
      };
      const mix = (top: readonly number[], base: readonly number[]) => [0, 1, 2].map((i) => (top[i] ?? 0) * (top[3] ?? 1) + (base[i] ?? 0) * (1 - (top[3] ?? 1)));
      const luminance = (c: readonly number[]) => {
        const [r = 0, g = 0, b = 0] = c.slice(0, 3).map((v) => (v / 255 <= 0.04045 ? v / 255 / 12.92 : ((v / 255 + 0.055) / 1.055) ** 2.4));
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
      };
      const ratio = (a: readonly number[], b: readonly number[]) => (Math.max(luminance(a), luminance(b)) + 0.05) / (Math.min(luminance(a), luminance(b)) + 0.05);
      const page = parse(getComputedStyle(document.body).backgroundColor);
      const probe = document.createElement('span');
      probe.style.transition = 'none';
      document.body.append(probe);
      const read = (name: string) => {
        probe.style.color = `var(--co-color-${name})`;
        return parse(getComputedStyle(probe).color);
      };
      const found: string[] = [];
      for (const name of names) {
        document.documentElement.dataset.themeColor = name;
        const primary = read('primary');
        const on = ratio(mix(read('on-primary'), primary), primary);
        const text = ratio(read('primary-text'), page);
        if (on < 3 || text < 3) found.push(`${name || 'blue'} ${on.toFixed(2)} ${text.toFixed(2)}`);
      }
      return found;
    }, ['', ...Object.keys(CoTokens.themeColor).map((name) => name.replace(/[A-Z]/g, (c) => `-${c.toLowerCase()}`))]);
    expect(low, theme).toEqual([]);
  }
});

test('高对比度下次要文字升一级', async ({ page }) => {
  await open(page, story('布局-应用骨架--设置'), 'light');
  const read = () => page.evaluate(() => getComputedStyle(document.documentElement).getPropertyValue('--co-color-label2').trim());
  const normal = await read();
  await page.emulateMedia({ contrast: 'more' });
  expect(await read()).not.toBe(normal);
});

test('宽 320 不出现横向滚动', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 640 });
  for (const id of ['布局-应用骨架--设置', '布局-应用骨架--默认', '输入-表单控件--默认']) {
    await open(page, story(id), 'light');
    await settle(page);
    const size = await page.evaluate(() => [document.documentElement.scrollWidth, document.documentElement.clientWidth]);
    expect(size[0], id).toBeLessThanOrEqual((size[1] ?? 0) + 1);
  }
});

test('放大到 200% 不出现横向滚动', async ({ page }) => {
  await open(page, story('布局-应用骨架--设置'), 'light');
  await page.evaluate(() => (document.documentElement.style.fontSize = '32px'));
  await page.waitForTimeout(200);
  const size = await page.evaluate(() => [document.documentElement.scrollWidth, document.documentElement.clientWidth]);
  expect(size[0]).toBeLessThanOrEqual((size[1] ?? 0) + 1);
});
