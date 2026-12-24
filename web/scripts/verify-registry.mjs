// 按 README“拷入组件”的步骤，在全新的 Vite + React + TypeScript 工程里从本地注册表安装全部组件，再做类型检查与构建。
// 需要联网下载 npm 包。工程建在 dist/registry-check/app，注册表由本脚本在 127.0.0.1 上临时提供。
import { spawn } from 'node:child_process';
import { copyFileSync, mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { join } from 'node:path';

const web = new URL('..', import.meta.url).pathname;
const files = join(web, 'scripts/registry-check');
const registry = join(web, 'dist/r');
const app = join(web, 'dist/registry-check/app');
const shadcn = 'shadcn@4.23.1';
const items = ['coloros-base', 'icon', 'progress', 'button', 'controls', 'field', 'time-field', 'list', 'dialog', 'panel', 'menu', 'popover', 'toaster', 'sortable-list', 'chart', 'shell', 'showcase'];

// 子进程要异步等：注册表由本进程提供，同步等待会让服务器无法应答
const run = (command, args, cwd = app) =>
  new Promise((done, fail) => {
    console.log(`$ ${command} ${args.join(' ')}`);
    spawn(command, args, { cwd, stdio: 'inherit' }).on('exit', (code) => (code === 0 ? done() : fail(new Error(`${command} ${args[0]} 退出码 ${code}`))));
  });

await run('npm', ['run', 'registry'], web);
// 只提供注册表里登记过的文件，其他路径一律 404
const allowed = new Set(['registry.json', ...JSON.parse(readFileSync(join(web, 'registry.json'), 'utf8')).items.map((item) => `${item.name}.json`)]);
const server = createServer((request, response) => {
  const name = new URL(request.url ?? '/', 'http://localhost').pathname.slice(1);
  if (!allowed.has(name)) {
    response.statusCode = 404;
    response.end();
    return;
  }
  response.setHeader('content-type', 'application/json');
  response.end(readFileSync(join(registry, name)));
});
await new Promise((ready) => server.listen(0, '127.0.0.1', ready));
const address = server.address();
const base = `http://127.0.0.1:${typeof address === 'object' && address ? address.port : 0}`;
for (const [path, status] of [['/registry.json', 200], ['/button.json', 200], ['/%2e%2e%2fpackage.json', 404],['/%2e%2e%2f%2e%2e%2fpackage.json', 404], ['/..%5c..%5cpackage.json', 404], ['/README.md', 404]]) {
  const got = (await fetch(`${base}${path}`)).status;
  if (got !== status) throw new Error(`注册表服务器 ${path} 应返回 ${status}，实际 ${got}`);
}

try {
  rmSync(app, { recursive: true, force: true });
  mkdirSync(app, { recursive: true });
  await run('npm', ['create', 'vite@latest', '.', '--', '--template', 'react-ts', '--no-interactive']);
  await run('npm', ['install']);
  await run('npm', ['install', 'tailwindcss', '@tailwindcss/vite']);
  await run('npm', ['install', '-D', '@types/node']);
  for (const name of ['vite.config.ts', 'tsconfig.json', 'tsconfig.app.json']) copyFileSync(join(files, name), join(app, name));
  copyFileSync(join(files, 'base.css'), join(app, 'src/index.css'));
  await run('npx', ['--yes', shadcn, 'init', '--base', 'radix', '--preset', 'nova', '--yes', '--no-monorepo']);
  const config = JSON.parse(readFileSync(join(app, 'components.json'), 'utf8'));
  config.registries = { ...config.registries, '@coloros': `${base}/{name}.json` };
  writeFileSync(join(app, 'components.json'), `${JSON.stringify(config, null, 2)}\n`);
  await run('npx', ['--yes', shadcn, 'add', ...items.map((item) => `@coloros/${item}`), '--overwrite', '--yes']);
  copyFileSync(join(files, 'index.css'), join(app, 'src/index.css'));
  copyFileSync(join(files, 'App.tsx'), join(app, 'src/App.tsx'));
  rmSync(join(app, 'src/App.css'), { force: true });
  await run('npx', ['tsc', '-b']);
  await run('npx', ['vite', 'build']);
  console.log(`全新工程安装 ${items.length} 个组件后类型检查与构建通过：${app}`);
} finally {
  server.close();
}
