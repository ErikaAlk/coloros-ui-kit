import type { Meta, StoryObj } from '@storybook/react-vite';
import { useState } from 'react';
import { Chart, type ChartSeries } from '@/components/ui/chart';
import { Card } from '@/components/ui/list';
import { SortableList } from '@/components/ui/sortable-list';

const meta: Meta = { title: '数据/图表与排序' };
export default meta;
type Story = StoryObj;

const week = [
  { day: '周一', minutes: 32, last: 20 },
  { day: '周二', minutes: 45, last: 38 },
  { day: '周三', minutes: 28, last: 41 },
  { day: '周四', minutes: 60, last: 35 },
  { day: '周五', minutes: 52, last: 30 },
  { day: '周六', minutes: 88, last: 64 },
  { day: '周日', minutes: 74, last: 70 },
];
const byKind = [
  { video: 15, book: 10, excerpt: 5 },
  { video: 22, book: 12, excerpt: 8 },
  { video: 18, book: 20, excerpt: 6 },
  { video: 25, book: 16, excerpt: 10 },
  { video: 30, book: 22, excerpt: 9 },
  { video: 40, book: 28, excerpt: 14 },
  { video: 35, book: 24, excerpt: 12 },
].flatMap((rest, i) => week.slice(i, i + 1).map((day) => ({ ...day, ...rest })));
const minutes = (n: number) => `${n} 分钟`;
const compare: ChartSeries[] = [
  { key: 'minutes', label: '本周', role: 'accent' },
  { key: 'last', label: '上周', role: 'muted' },
];

function Reading({ series, state = 'ready', data = week, summary = '本周共 379 分钟，比上周多 81 分钟' }: { series: ChartSeries[]; state?: 'ready' | 'loading' | 'empty' | 'error'; data?: typeof week; summary?: string }) {
  const [current, setCurrent] = useState(state);
  return (
    <Card>
      <Chart title="阅读时长" summary={summary} xKey="day" xLabel="日期" highlight="周日" data={data} series={series} format={minutes} state={current} emptyTitle="无阅读记录" onRetry={() => setCurrent('ready')} />
    </Card>
  );
}

function Sort({ disabled = false, count = 5 }: { disabled?: boolean; count?: number }) {
  const [items, setItems] = useState(['城市步行路线', '长跑训练', '周末书单', '咖啡冲煮记录', '旅行清单', '装修报价', '播客笔记', '体检报告', '家庭账本', '读书摘抄', '会议纪要', '健身计划'].slice(0, count).map((label, i) => ({ id: `n${i}`, label })));
  return <SortableList label="笔记本" items={items} onReorder={setItems} disabled={disabled} renderItem={(item) => <span className="block truncate text-d-title">{item.label}</span>} />;
}

export const 默认: Story = { render: () => <Reading series={[{ key: 'minutes', label: '本周', type: 'bar' }]} /> };
export const 对照: Story = { render: () => <Reading series={compare} /> };
export const 面积: Story = { render: () => <Reading series={[{ key: 'minutes', label: '本周', type: 'area' }]} /> };
export const 多分类: Story = {
  render: () => (
    <Reading
      data={byKind}
      summary="文章 379 分钟，播客 298 分钟，视频 185 分钟，书籍 132 分钟，摘抄 64 分钟"
      series={[
        { key: 'minutes', label: '文章', role: 1 },
        { key: 'last', label: '播客', role: 2 },
        { key: 'video', label: '视频', role: 3 },
        { key: 'book', label: '书籍', role: 4 },
        { key: 'excerpt', label: '摘抄', role: 5 },
      ]}
    />
  ),
};
export const 加载: Story = { render: () => <Reading series={compare} state="loading" /> };
export const 空: Story = { render: () => <Reading series={compare} data={[]} /> };
export const 报错: Story = { render: () => <Reading series={compare} state="error" /> };
export const 排序: Story = { render: () => <Sort /> };
export const 长列表排序: Story = {
  render: () => (
    <div data-testid="scroller" className="h-72 overflow-y-auto rounded-xl">
      <Sort count={12} />
    </div>
  ),
};
export const 按压: Story = { render: () => <Sort />, parameters: { pseudo: { active: true } } };
export const 聚焦: Story = { render: () => <Sort />, parameters: { pseudo: { focusVisible: ['button'] } } };
export const 选中: Story = { name: '选中（行悬停）', render: () => <Sort />, parameters: { pseudo: { hover: true } } };
export const 禁用: Story = { render: () => <Sort disabled /> };
