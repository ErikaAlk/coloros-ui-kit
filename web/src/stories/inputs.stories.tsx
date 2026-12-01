import type { Meta, StoryObj } from '@storybook/react-vite';
import { useState } from 'react';
import { Checkbox, Chip, RadioGroup, RadioRow, Segmented, Slider, Switch } from '@/components/ui/controls';
import { SearchField, TextArea, TextField } from '@/components/ui/field';
import { ListGroup, ListRow } from '@/components/ui/list';
import { Select } from '@/components/ui/menu';
import { Skeleton } from '@/components/ui/progress';

const meta: Meta = { title: '输入/表单控件' };
export default meta;
type Story = StoryObj;

const sorts = [
  { value: 'updated', label: '最近更新' },
  { value: 'created', label: '创建时间' },
  { value: 'title', label: '标题' },
  { value: 'size', label: '文件大小', disabled: true },
];

function Form({ disabled = false, error }: { disabled?: boolean; error?: string }) {
  const [query, setQuery] = useState('');
  const [sort, setSort] = useState('updated');
  const [range, setRange] = useState('week');
  return (
    <div className="flex max-w-md flex-col gap-4">
      <TextField label="名称" defaultValue={error ? '' : '周末书单'} error={error} disabled={disabled} />
      <TextArea label="备注" placeholder="选填" disabled={disabled} />
      <SearchField label="搜索笔记" value={query} onValueChange={setQuery} disabled={disabled} />
      <div>
        <Select label="排序方式" value={sort} onValueChange={setSort} options={sorts} disabled={disabled} invalid={Boolean(error)} />
      </div>
      <Segmented
        label="统计范围"
        value={range}
        onValueChange={setRange}
        disabled={disabled}
        options={[
          { value: 'week', label: '周' },
          { value: 'month', label: '月' },
        ]}
      />
      <Slider label="字号" defaultValue={[40]} max={100} step={1} disabled={disabled} />
      <div className="flex flex-wrap items-center gap-4">
        <Switch aria-label="自动同步" defaultChecked disabled={disabled} />
        <Checkbox aria-label="全选" defaultChecked disabled={disabled} />
        <Checkbox aria-label="部分选中" checked="indeterminate" disabled={disabled} />
        <Checkbox aria-label="未选" disabled={disabled} />
        <Chip selected disabled={disabled}>
          文章
        </Chip>
      </div>
    </div>
  );
}

export const 默认: Story = { render: () => <Form /> };
export const 按压: Story = { render: () => <Form />, parameters: { pseudo: { active: true } } };
export const 聚焦: Story = { render: () => <Form />, parameters: { pseudo: { focusVisible: ['button', 'input', 'textarea', '[role=slider]'] } } };
export const 禁用: Story = { render: () => <Form disabled /> };
export const 报错: Story = { render: () => <Form error="名称不能为空" /> };
export const 选中: Story = {
  render: function Render() {
    const [value, setValue] = useState('wifi');
    return (
      <RadioGroup aria-label="下载方式" value={value} onValueChange={setValue} className="max-w-md">
        <RadioRow value="wifi">
          仅 Wi-Fi
        </RadioRow>
        <RadioRow value="all" description="可能消耗移动数据流量">
          Wi-Fi 与移动网络
        </RadioRow>
        <RadioRow value="ask" disabled>
          每次询问
        </RadioRow>
      </RadioGroup>
    );
  },
};
export const 加载: Story = {
  render: () => (
    <div role="status" className="flex max-w-md flex-col gap-4">
      <span className="sr-only">正在加载设置</span>
      {[0, 1, 2].map((i) => (
        <Skeleton key={i} className="h-(--co-d-input) w-full rounded-full" />
      ))}
    </div>
  ),
};
export const 空: Story = {
  render: () => (
    <div className="flex max-w-md flex-col gap-4">
      <Select label="排序方式" value={undefined} onValueChange={() => undefined} options={sorts} block />
      <SearchField label="搜索笔记" value="" onValueChange={() => undefined} />
    </div>
  ),
};
export const 设置页: Story = {
  render: function Render() {
    const [sync, setSync] = useState(true);
    return (
      <div className="flex flex-col gap-(--co-d-group-gap)">
        <ListGroup>
          <ListRow title="自动同步" trailing={<Switch aria-label="自动同步" checked={sync} onCheckedChange={setSync} />} />
        </ListGroup>
        <ListGroup title="同步范围" footer="笔记会上传到你的云端账号，其他设备登录后可见">
          <ListRow title="笔记" trailing={<Switch aria-label="同步笔记" defaultChecked disabled={!sync} />} disabled={!sync} />
          <ListRow title="附件" value="仅 Wi-Fi" onSelect={() => undefined} disabled={!sync} />
        </ListGroup>
      </div>
    );
  },
};
