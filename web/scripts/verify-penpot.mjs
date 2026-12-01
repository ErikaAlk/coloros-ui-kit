// 用 Penpot 官方的 @penpot/library（以 Penpot 2.19 构建）导入 tokens/coloros17.penpot.json：
// addTokensLib 调用 Penpot 导入多集合 DTCG 文件时的同一段解析与结构校验；无法识别的类型会被它丢弃，所以逐集合核对数量。
// 通过后导出 dist/penpot/coloros17.penpot，可直接在 Penpot 里打开。
import { createWriteStream, mkdirSync, readFileSync } from 'node:fs';
import { Writable } from 'node:stream';
import * as penpot from '@penpot/library';

const source = new URL('../../tokens/coloros17.penpot.json', import.meta.url);
const json = JSON.parse(readFileSync(source, 'utf8'));

const count = (node) => Object.entries(node).reduce((n, [key, value]) => (key.startsWith('$') ? n : n + ('$value' in value ? 1 : count(value))), 0);
const expected = Object.fromEntries(json.$metadata.tokenSetOrder.map((name) => [name, count(json[name])]));

const context = penpot.createBuildContext();
const fileId = context.addFile({ name: 'ColorOS 17 设计变量' });
context.addPage({ name: '设计变量' });
context.addTokensLib(JSON.stringify(json));
context.closePage?.();
context.closeFile();

const lib = context.getInternalState().files[fileId].data.tokensLib;
if (!lib) throw new Error('Penpot 没有接受这个文件');
const state = JSON.parse(JSON.stringify(lib));
const sets = state.sets ?? state;
const actual = {};
const walk = (node, path) => {
  for (const [key, value] of Object.entries(node ?? {})) {
    if (value && typeof value === 'object' && 'tokens' in value && 'name' in value) actual[value.name] = Object.keys(value.tokens).length;
    else if (value && typeof value === 'object') walk(value, [...path, key]);
  }
};
walk(sets, []);
const themes = JSON.stringify(state.themes ?? {});

const problems = [];
for (const [name, n] of Object.entries(expected)) if (actual[name] !== n) problems.push(`${name}：文件 ${n} 个，Penpot 读入 ${actual[name]} 个`);
for (const theme of ['浅色', '深色']) if (!themes.includes(theme)) problems.push(`缺少主题 ${theme}`);
if (problems.length) throw new Error(problems.join('\n'));

mkdirSync(new URL('../dist/penpot/', import.meta.url), { recursive: true });
await penpot.exportStream(context, Writable.toWeb(createWriteStream(new URL('../dist/penpot/coloros17.penpot', import.meta.url))));
console.log('Penpot 读入', actual, '主题 浅色、深色', '已导出 dist/penpot/coloros17.penpot');
