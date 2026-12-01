import { expect, test } from '@playwright/test';
import { readFileSync, readdirSync } from 'node:fs';
import { resolve } from 'node:path';
import { storyTargets, targetsFile } from './targets';

test.skip(Boolean(targetsFile), '只验收本库组件');

const required = ['默认', '按压', '聚焦', '选中', '禁用', '空', '加载', '报错'];

test('每组故事覆盖全部状态', ({}, info) => {
  test.skip(info.project.name !== 'pc');
  const groups = Map.groupBy(storyTargets(), (target) => target.title ?? '');
  // 按钮没有“空”和“报错”：没有内容的按钮不存在，失败由按钮旁的提示表达
  const exempt: Record<string, string[]> = { '操作/按钮': ['空', '报错'] };
  const missing = [...groups].flatMap(([title, items]) =>
    required.filter((state) => !exempt[title]?.includes(state) && !items.some((item) => item.state?.startsWith(state))).map((state) => `${title} 缺 ${state}`),
  );
  expect(missing).toEqual([]);
});

test('每个导出的组件都有故事', ({}, info) => {
  test.skip(info.project.name !== 'pc');
  const root = resolve(import.meta.dirname, '../src');
  const stories = readdirSync(`${root}/stories`).map((file) => readFileSync(`${root}/stories/${file}`, 'utf8')).join('\n');
  const components = readdirSync(`${root}/components/ui`).flatMap((file) => [...readFileSync(`${root}/components/ui/${file}`, 'utf8').matchAll(/^export function ([A-Z]\w+)/gm)].map((match) => match[1] ?? ''));
  const indirect = ['TooltipGroup', 'BorderBeam', 'FieldFrame'];
  expect(components.filter((name) => !indirect.includes(name) && !new RegExp(`<${name}\\b`).test(stories))).toEqual([]);
});

test('组件只引用 token，不散写颜色', ({}, info) => {
  test.skip(info.project.name !== 'pc');
  const root = resolve(import.meta.dirname, '../src/components/ui');
  const hits = readdirSync(root).flatMap((file) =>
    [...readFileSync(`${root}/${file}`, 'utf8').matchAll(/#[0-9a-fA-F]{6,8}\b|\b(?:bg|text|fill|stroke)-(?:gray|slate|zinc|neutral|blue|red|green|violet|purple|black|white)(?:-\d+)?\b|\brgba?\(/g)].map((match) => `${file} ${match[0]}`),
  );
  expect(hits).toEqual([]);
});
