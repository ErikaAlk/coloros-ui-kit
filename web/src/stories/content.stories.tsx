import type { Meta, StoryObj } from '@storybook/react-vite';
import { BookOpen, Headphones, Star } from 'lucide-react';
import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Icon } from '@/components/ui/icon';
import { Card, EmptyState, ListGroup, ListRow } from '@/components/ui/list';
import { Skeleton } from '@/components/ui/progress';

const meta: Meta = { title: '内容/列表与卡片' };
export default meta;
type Story = StoryObj;

const rows = [
  { id: 'a', title: '长跑训练的恢复周怎么排', summary: '昨天 ｜ 1,240 字' },
  { id: 'b', title: '城市步行路线', summary: '11月28日 ｜ 860 字' },
  { id: 'c', title: 'https://example.com/workspaces/acme/projects/q3-launch/docs/9f8e7d6c5b4a', summary: '11月21日 ｜ 链接' },
];

const List = ({ selected, disabled }: { selected?: string; disabled?: boolean }) => (
  <ListGroup title="最近阅读">
    {rows.map((row) => (
      <ListRow key={row.id} title={row.title} summary={row.summary} leading={<Icon as={row.id === 'b' ? Headphones : BookOpen} />} selected={row.id === selected} disabled={disabled} onSelect={() => undefined} />
    ))}
  </ListGroup>
);

export const 默认: Story = {
  render: () => (
    <div className="flex flex-col gap-(--co-d-group-gap)">
      <List />
      <div className="grid gap-3 medium:grid-cols-2">
        <Card>
          <h2 className="text-d-title">本周阅读</h2>
          <p className="mt-1 text-d-meta text-label2">6 小时 19 分钟</p>
        </Card>
        <Card>
          <h2 className="text-d-title">连续阅读</h2>
          <p className="mt-1 text-d-meta text-label2">12 天</p>
        </Card>
      </div>
    </div>
  ),
};
export const 悬停: Story = { render: () => <List />, parameters: { pseudo: { hover: true } } };
export const 按压: Story = { render: () => <List />, parameters: { pseudo: { active: true } } };
export const 聚焦: Story = { render: () => <List />, parameters: { pseudo: { focusVisible: ['button', 'a'] } } };
export const 选中: Story = { render: () => <List selected="b" /> };
export const 禁用: Story = { render: () => <List disabled /> };
export const 空: Story = {
  render: () => <EmptyState title="无收藏" illustration={<Icon as={Star} className="size-12 text-label3" />} />,
};
export const 加载: Story = {
  render: () => (
    <div role="status">
      <span className="sr-only">正在加载列表</span>
      <ListGroup title="最近阅读">
        {rows.map((row) => (
          <div key={row.id} role="listitem" className="relative flex min-h-(--co-d-row) flex-col justify-center gap-1.5 px-4 py-2.5">
            <Skeleton className="h-4 w-3/5" />
            <Skeleton className="h-3 w-2/5" />
          </div>
        ))}
      </ListGroup>
    </div>
  ),
};
export const 报错: Story = {
  render: function Render() {
    const [tries, setTries] = useState(0);
    return <EmptyState title="无网络连接" description={tries ? '仍未连接，请检查网络设置' : '请检查你的网络设置'} action={<Button onClick={() => setTries(tries + 1)}>重试</Button>} />;
  },
};
export const 超长内容: Story = {
  render: () => (
    <div className="w-72">
      <ListGroup>
        <ListRow title="Benachrichtigungseinstellungen und Datenschutzerklärung" summary="bartholomew.fitzgerald@northwind-industries-holdings.example.com" value="已关闭" onSelect={() => undefined} />
        <ListRow title="王秀英" summary="👩🏽‍💻 Đặng Thị Ngọc Hân" value="1,234,567" onSelect={() => undefined} />
      </ListGroup>
    </div>
  ),
};
