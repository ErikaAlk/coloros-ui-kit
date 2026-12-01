# 第三方声明

本仓库直接包含或改写了下列第三方内容。以 npm 依赖方式使用的库（Radix UI、Tailwind CSS、Motion、Floating UI、Sonner、dnd kit、Recharts、lucide-react、Storybook、Playwright、shadcn、@penpot/library）不随本仓库分发，许可证随各自的包提供。

## Lucide

`desktop/coloros_desktop/icons/*.svg` 取自 lucide-static 1.85.0，许可证全文在同目录的 `LICENSE`。

```
ISC License
Copyright (c) 2026 Lucide Icons and Contributors
```

其中部分图标源自 Feather（MIT，Copyright (c) 2013-present Cole Bemis），声明同样在该 `LICENSE` 中。

## Magic UI

`web/src/components/ui/showcase.tsx` 参照 Magic UI 的 blur-fade、number-ticker、border-beam、magic-card 源码改写（参数与颜色换成本库 token，去掉循环）。

```
MIT License

Copyright (c) Magic UI

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## shadcn/ui

`web/components.json`、`web/registry.json` 与组件的组织方式沿用 shadcn/ui（MIT，Copyright (c) 2023 shadcn）的约定；组件源码为本库自写，Tailwind 主题映射了 shadcn 的语义变量名。
