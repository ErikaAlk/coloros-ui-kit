import type { Meta, StoryObj } from '@storybook/react-vite';
import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { EmptyState } from '@/components/ui/list';
import { Skeleton } from '@/components/ui/progress';
import { BlurFade, NumberTicker, SpotlightCard } from '@/components/ui/showcase';

const meta: Meta = { title: '展示/首屏与展示卡片' };
export default meta;
type Story = StoryObj;

function Hero({ disabled = false }: { disabled?: boolean }) {
  return (
    <div className="flex min-h-96 flex-col items-center justify-center gap-4 text-center">
      <BlurFade>
        <h1 className="text-display-s">把读过的留下来</h1>
      </BlurFade>
      <BlurFade index={1}>
        <p className="text-body-x-l text-label2">文章、播客和摘抄放在同一个笔记本里</p>
      </BlurFade>
      <BlurFade index={2}>
        <Button variant="primary" disabled={disabled}>
          开始记录
        </Button>
      </BlurFade>
    </div>
  );
}

const Cards = ({ beam = false }: { beam?: boolean }) => (
  <div className="grid gap-3 medium:grid-cols-2">
    <SpotlightCard beam={beam}>
      <h2 className="text-d-title">已记录</h2>
      <p className="mt-2 text-display-s">
        <NumberTicker value={1284} /> 篇
      </p>
    </SpotlightCard>
    <SpotlightCard>
      <h2 className="text-d-title">已阅读</h2>
      <p className="mt-2 text-display-s">
        <NumberTicker value={96} /> 小时
      </p>
    </SpotlightCard>
  </div>
);

export const 默认: Story = { render: () => <Hero /> };
export const 展示卡片: Story = { render: () => <Cards /> };
export const 边框流光: Story = { render: () => <Cards beam /> };
export const 悬停: Story = { render: () => <Cards />, parameters: { pseudo: { hover: true } } };
export const 按压: Story = { render: () => <Hero />, parameters: { pseudo: { active: true } } };
export const 聚焦: Story = { render: () => <Hero />, parameters: { pseudo: { focusVisible: ['button'] } } };
export const 选中: Story = {
  name: '选中（数值变化）',
  render: function Render() {
    const [value, setValue] = useState(12);
    return (
      <div className="flex items-center gap-4">
        <span className="text-display-s">
          <NumberTicker value={value} /> 天
        </span>
        <Button onClick={() => setValue(value + 1)}>打卡</Button>
      </div>
    );
  },
};
export const 禁用: Story = { render: () => <Hero disabled /> };
export const 加载: Story = {
  render: () => (
    <div role="status" className="grid gap-3 medium:grid-cols-2">
      <span className="sr-only">正在加载</span>
      <Skeleton className="h-32 rounded-[var(--co-d-card-radius)]" />
      <Skeleton className="h-32 rounded-[var(--co-d-card-radius)]" />
    </div>
  ),
};
export const 空: Story = { render: () => <EmptyState title="无记录" /> };
export const 报错: Story = { render: () => <EmptyState title="无网络连接" description="请检查你的网络设置" action={<Button>重试</Button>} /> };
