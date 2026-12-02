import { existsSync, readFileSync } from 'node:fs';
import { resolve } from 'node:path';

/**
 * 验收对象。默认检查本库的 Storybook；检查别的应用时把 CO_TARGETS 指向一个 JSON 文件：
 * [{ "name": "首页", "url": "http://127.0.0.1:5173/", "ready": "main", "dark": "class" }]
 * dark：class 表示给 <html> 加 .dark，media 表示只切 prefers-color-scheme，默认 media。
 */
export type Target = { name: string; url: string; ready?: string; dark?: 'class' | 'media'; title?: string; state?: string };

export const targetsFile = process.env.CO_TARGETS;

type StoryEntry = { id: string; type: string; title: string; name: string };

export function storyTargets(): Target[] {
  const index = resolve(import.meta.dirname, '../dist/storybook/index.json');
  if (!existsSync(index)) throw new Error('先运行 npm run build-storybook');
  const { entries } = JSON.parse(readFileSync(index, 'utf8')) as { entries: Record<string, StoryEntry> };
  return Object.values(entries)
    // “工程/”下是验收用的检查页（如服务端渲染），由各自的检查打开，不参与外观验收
    .filter((entry) => entry.type === 'story' && !entry.title.startsWith('工程/'))
    .map((entry) => ({
      name: `${entry.title.replaceAll('/', '-')}-${entry.name}`,
      url: `/iframe.html?id=${encodeURIComponent(entry.id)}&viewMode=story`,
      ready: '#storybook-root > *',
      title: entry.title,
      state: entry.name,
    }));
}

export function loadTargets(): Target[] {
  return targetsFile ? (JSON.parse(readFileSync(targetsFile, 'utf8')) as Target[]) : storyTargets();
}
