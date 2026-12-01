import type { Page } from '@playwright/test';
import type { Target } from './targets';

export type Theme = 'light' | 'dark';
export type Finding = { rule: string; where: string; detail: string };

/** 打开验收对象并等到可检查的状态。 */
export async function open(page: Page, target: Target, theme: Theme, reducedMotion: 'reduce' | 'no-preference' = 'no-preference') {
  await page.emulateMedia({ colorScheme: theme, reducedMotion });
  const story = target.url.startsWith('/iframe.html');
  await page.goto(story ? `${target.url}&globals=theme:${theme}` : target.url);
  await page.locator(target.ready ?? 'body').first().waitFor({ state: 'attached' });
  if (target.dark === 'class') await page.evaluate((dark) => document.documentElement.classList.toggle('dark', dark), theme === 'dark');
  await page.evaluate(() => document.fonts.ready);
}

/** 等页面上的动画全部结束。 */
export async function settle(page: Page) {
  await page.waitForFunction(() => document.getAnimations().every((a) => a.playState !== 'running' || a.effect?.getComputedTiming().iterations === Infinity), undefined, { timeout: 4000 });
  // 数字滚动走到终值：画面上的数与读屏读到的一致
  await page.waitForFunction(() => [...document.querySelectorAll('[data-slot=number-ticker]')].every((el) => el.firstElementChild?.textContent === el.lastElementChild?.textContent), undefined, { timeout: 4000 });
  // 由脚本逐帧驱动的弹簧不在 getAnimations 里，等主要元素的位置与文字连续 120ms 不变
  await page.evaluate(
    () =>
      new Promise<void>((done) => {
        const read = () => JSON.stringify([...document.querySelectorAll('[data-slot], [data-sonner-toast]')].map((el) => [el.getBoundingClientRect(), el.textContent]));
        const start = performance.now();
        let last = read();
        let since = start;
        const tick = () => {
          const now = performance.now();
          const next = read();
          if (next !== last) {
            last = next;
            since = now;
          }
          if (now - since > 120 || now - start > 3000) done();
          else requestAnimationFrame(tick);
        };
        requestAnimationFrame(tick);
      }),
  );
}

/** 溢出：整页不出现横向滚动；文字不被裁掉；可见控件不落在视口之外。 */
export function overflow(page: Page): Promise<Finding[]> {
  return page.evaluate(() => {
    const found: { rule: string; where: string; detail: string }[] = [];
    const name = (el: Element) => `${el.tagName.toLowerCase()}${el.getAttribute('data-slot') ? `[${el.getAttribute('data-slot')}]` : ''} “${(el.textContent ?? '').trim().slice(0, 24)}”`;
    const root = document.documentElement;
    if (root.scrollWidth > root.clientWidth + 1) found.push({ rule: 'page-overflow', where: 'html', detail: `${root.scrollWidth} > ${root.clientWidth}` });
    for (const el of document.querySelectorAll<HTMLElement>('body *')) {
      const style = getComputedStyle(el);
      if (style.visibility === 'hidden' || style.display === 'none' || el.closest('.sr-only, [aria-hidden=true], svg')) continue;
      const box = el.getBoundingClientRect();
      if (!box.width || !box.height) continue;
      const own = [...el.childNodes].some((n) => n.nodeType === Node.TEXT_NODE && n.textContent?.trim());
      const clips = ['hidden', 'clip'].includes(style.overflowX) && style.textOverflow !== 'ellipsis' && !style.webkitLineClamp.match(/\d/);
      if (own && clips && el.scrollWidth > el.clientWidth + 1) found.push({ rule: 'text-clipped', where: name(el), detail: `${el.scrollWidth} > ${el.clientWidth}` });
      if (own && style.overflowX === 'visible' && el.scrollWidth > el.clientWidth + 1 && style.display !== 'inline') found.push({ rule: 'text-overflow', where: name(el), detail: `${el.scrollWidth} > ${el.clientWidth}` });
      if (el.matches('button, a[href], input, textarea, [role=button], [role=switch], [role=slider]') && (box.left < -1 || box.right > root.clientWidth + 1)) {
        let scroller = el.parentElement;
        while (scroller && !['auto', 'scroll'].includes(getComputedStyle(scroller).overflowX)) scroller = scroller.parentElement;
        if (!scroller) found.push({ rule: 'control-offscreen', where: name(el), detail: `${Math.round(box.left)}–${Math.round(box.right)} / ${root.clientWidth}` });
      }
    }
    return found;
  });
}

/** 容器间距：卡片不嵌套、不进对话框与面板；上下相邻的独立卡片至少 12，并排至少 8；内容不贴视口边。 */
export function spacing(page: Page): Promise<Finding[]> {
  return page.evaluate(() => {
    const found: { rule: string; where: string; detail: string }[] = [];
    const shown = (el: Element) => el.getClientRects().length > 0;
    const cards = [...document.querySelectorAll<HTMLElement>('[data-slot=card], [data-slot=spotlight-card], [data-slot=sortable-list], [data-slot=list-group] > [role=list]')].filter(shown);
    for (const card of cards) {
      if (cards.some((other) => other !== card && other.contains(card))) found.push({ rule: 'nested-card', where: card.dataset.slot ?? 'list', detail: '卡片里套了卡片' });
      if (card.closest('[role=dialog], [role=alertdialog]')) found.push({ rule: 'card-in-dialog', where: card.dataset.slot ?? 'list', detail: '对话框或面板里放了卡片' });
      const box = card.getBoundingClientRect();
      const bleeds = card.closest('[data-testid=scroller]');
      if (!bleeds && (box.left < 12 || box.right > innerWidth - 12)) found.push({ rule: 'card-viewport-edge', where: card.dataset.slot ?? 'list', detail: `${Math.round(box.left)} / ${Math.round(innerWidth - box.right)}` });
    }
    const boxes = cards.map((card) => card.getBoundingClientRect());
    boxes.forEach((a, i) =>
      boxes.slice(i + 1).forEach((b) => {
        const overlapX = Math.min(a.right, b.right) - Math.max(a.left, b.left);
        const overlapY = Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top);
        const gapY = Math.max(b.top - a.bottom, a.top - b.bottom);
        const gapX = Math.max(b.left - a.right, a.left - b.right);
        if (overlapX > 4 && gapY >= 0 && gapY < 11.5) found.push({ rule: 'card-gap', where: '上下相邻的卡片', detail: `${gapY.toFixed(1)} < 12` });
        if (overlapY > 4 && gapX >= 0 && gapX < 7.5) found.push({ rule: 'card-gap-side', where: '并排的卡片', detail: `${gapX.toFixed(1)} < 8` });
      }),
    );
    return found;
  });
}

/** 命中区：触控视口按 COUI 原尺寸（主要控件高 ≥ 40，开关等原件例外），键鼠视口 ≥ 24。 */
export function targets(page: Page): Promise<Finding[]> {
  return page.evaluate(() => {
    const coarse = matchMedia('(pointer: coarse)').matches;
    const found: { rule: string; where: string; detail: string }[] = [];
    const exempt = '[data-slot=switch], [data-slot=checkbox], [data-slot=chip], [data-slot=segmented] *, [data-slot=slider] *, [data-sonner-toast] button, [role=separator], .sr-only, a';
    for (const el of document.querySelectorAll<HTMLElement>('button, [role=button], [role=menuitem], input, select, textarea, [role=option]')) {
      if (el.matches(exempt) || el.closest('[aria-hidden=true]') || !el.getClientRects().length || (el as HTMLButtonElement).disabled) continue;
      // 取布局尺寸，按压缩放不算
      const { offsetWidth: width, offsetHeight: height } = el;
      const small = el.classList.contains('h-(--co-d-button-small)');
      const min = coarse && !small ? 39.5 : 24;
      if (Math.min(width, height) < min) found.push({ rule: 'target-size', where: el.getAttribute('aria-label') ?? el.textContent?.trim().slice(0, 20) ?? el.tagName, detail: `${width.toFixed(0)}×${height.toFixed(0)} < ${min}` });
    }
    return found;
  });
}

/** 版式与内容规则：来自美学检查清单里可由页面直接判定的条目，规则名与 skill app-aesthetics-design 的 references/quality-checklist.md 一致。 */
export function craft(page: Page): Promise<Finding[]> {
  return page.evaluate(() => {
    const found: { rule: string; where: string; detail: string }[] = [];
    const text = (el: Element) => (el.textContent ?? '').trim().slice(0, 24);
    const add = (rule: string, el: Element, detail: string) => found.push({ rule, where: `${el.tagName.toLowerCase()} “${text(el)}”`, detail });
    const levels = [...document.querySelectorAll('h1,h2,h3,h4,h5,h6')].filter((h) => h.getClientRects().length).map((h) => Number(h.tagName[1]));
    levels.forEach((level, i) => {
      const previous = levels[i - 1];
      if (previous && level > previous + 1) found.push({ rule: 'skipped-heading', where: `h${previous} → h${level}`, detail: '标题级别跳级' });
    });
    for (const img of document.images) if (!img.getAttribute('src') || (img.complete && !img.naturalWidth)) add('broken-image', img, img.src);
    for (const el of document.querySelectorAll<HTMLElement>('body *')) {
      if (!el.getClientRects().length || el.closest('.sr-only, [aria-hidden=true], svg')) continue;
      const own = [...el.childNodes].filter((n) => n.nodeType === Node.TEXT_NODE).map((n) => n.textContent?.trim() ?? '').join('');
      const s = getComputedStyle(el);
      if (s.backgroundClip === 'text' && s.backgroundImage.includes('gradient')) add('gradient-text', el, s.backgroundImage.slice(0, 40));
      if (s.animationIterationCount === 'infinite' && !el.closest('[role=status], [data-slot=skeleton]') && s.animationName !== 'none') add('endless-motion', el, s.animationName);
      if (!own) continue;
      const size = Number.parseFloat(s.fontSize);
      if (size < 10) add('tiny-text', el, `${size}px`);
      if (size < 12 && !el.closest('[data-slot=floating-nav-bar]')) add('tiny-text', el, `${size}px`);
      const tracking = Number.parseFloat(s.letterSpacing) / size;
      if (tracking < -0.05) add('extreme-negative-tracking', el, s.letterSpacing);
      if (tracking > 0.05 && own.length > 12) add('wide-tracking', el, s.letterSpacing);
      const range = document.createRange();
      range.selectNodeContents(el);
      const lines = new Set([...range.getClientRects()].map((r) => Math.round(r.top))).size;
      const leading = Number.parseFloat(s.lineHeight) / size;
      if (lines > 1 && leading < 1.3) add('tight-leading', el, leading.toFixed(2));
      if (s.textAlign === 'justify') add('justified-text', el, s.textAlign);
      if (el.matches('p, li') && lines > 2) {
        const wide = /[㐀-鿿]/.test(own) ? el.clientWidth / size : el.clientWidth / (size * 0.5);
        const limit = /[㐀-鿿]/.test(own) ? 46 : 80;
        if (wide > limit) add('line-length', el, `${wide.toFixed(0)} 字`);
      }
      if (s.textTransform === 'uppercase' && own.length > 40) add('all-caps-body', el, '整段大写');
      if (/[!！]/.test(own)) add('exclamation', el, own);
      if (/\.\.\./.test(own)) add('ellipsis', el, own);
    }
    return found;
  });
}

/** 按 Tab 走一遍，返回依次获得焦点的控件及其焦点环是否可见、是否被遮住。 */
export async function walkFocus(page: Page, max = 60) {
  const seen: { id: string; label: string; x: number; y: number; ring: boolean; covered: boolean }[] = [];
  await page.evaluate(() => (document.activeElement as HTMLElement | null)?.blur());
  for (let i = 0; i < max; i += 1) {
    await page.keyboard.press('Tab');
    const step = await page.evaluate(() => {
      const el = document.activeElement as HTMLElement | null;
      if (!el || el === document.body) return null;
      el.dataset.coFocus ??= String(Math.random());
      const box = el.getBoundingClientRect();
      const s = getComputedStyle(el);
      const cx = box.left + box.width / 2;
      const cy = box.top + box.height / 2;
      const top = document.elementFromPoint(cx, cy);
      return {
        id: el.dataset.coFocus,
        label: el.getAttribute('aria-label') ?? (el.textContent ?? '').trim().slice(0, 20),
        x: Math.round(cx),
        y: Math.round(cy),
        ring: el.matches('[role=dialog], [role=alertdialog], [data-radix-focus-guard], [data-floating-ui-focus-guard]') || (s.outlineStyle !== 'none' && Number.parseFloat(s.outlineWidth) >= 1.5),
        covered: Boolean(top && !el.contains(top) && !top.contains(el)),
      };
    });
    if (!step) break;
    if (seen.some((s) => s.id === step.id)) break;
    seen.push(step);
  }
  return seen;
}
