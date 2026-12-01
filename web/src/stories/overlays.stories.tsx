import type { Meta, StoryObj } from '@storybook/react-vite';
import { Copy, Ellipsis, FolderInput, Info, Pencil, Search, Trash2 } from 'lucide-react';
import { useState } from 'react';
import { Button, IconButton } from '@/components/ui/button';
import { Segmented } from '@/components/ui/controls';
import { ConfirmDialog } from '@/components/ui/dialog';
import { TextField } from '@/components/ui/field';
import { Icon } from '@/components/ui/icon';
import { ListGroup, ListRow } from '@/components/ui/list';
import { ContextMenu, Menu, Select } from '@/components/ui/menu';
import { Panel } from '@/components/ui/panel';
import { Popover, Tooltip } from '@/components/ui/popover';
import { TimeField } from '@/components/ui/time-field';

const meta: Meta = { title: '浮层/弹层' };
export default meta;
type Story = StoryObj;

const actions = [
  { label: '重命名', icon: Pencil, shortcut: 'F2', onSelect: () => undefined },
  { label: '移动到', icon: FolderInput, onSelect: () => undefined },
  { label: '复制链接', icon: Copy, checked: true, onSelect: () => undefined },
  { label: '合并', disabled: true, onSelect: () => undefined },
  { label: '删除', icon: Trash2, danger: true, onSelect: () => undefined },
];

function Confirm({ loading = false, danger = true, startOpen = false }: { loading?: boolean; danger?: boolean; startOpen?: boolean }) {
  const [open, setOpen] = useState(startOpen);
  return (
    <>
      <Button onClick={() => setOpen(true)}>{danger ? '删除笔记' : '恢复笔记'}</Button>
      <ConfirmDialog
        open={open}
        onOpenChange={setOpen}
        title={danger ? '要删除 3 篇笔记吗？' : '要恢复 3 篇笔记吗？'}
        description={danger ? '删除后在“最近删除”中保留 30 天' : undefined}
        actionLabel={danger ? '删除 3 篇' : '恢复 3 篇'}
        danger={danger}
        loading={loading}
        onAction={() => setOpen(false)}
      />
    </>
  );
}

function Edit({ dirty = false, error, startOpen = false }: { dirty?: boolean; error?: string; startOpen?: boolean }) {
  const [open, setOpen] = useState(startOpen);
  const [repeat, setRepeat] = useState('day');
  const [time, setTime] = useState({ hour: 21, minute: 30 });
  return (
    <>
      <Button onClick={() => setOpen(true)}>新建提醒</Button>
      <Panel open={open} onOpenChange={setOpen} title="新建提醒" onDone={() => setOpen(false)} doneDisabled={Boolean(error)} dirty={dirty}>
        <div className="flex flex-col gap-4">
          <Segmented
            label="重复"
            value={repeat}
            onValueChange={setRepeat}
            options={[
              { value: 'once', label: '不重复' },
              { value: 'day', label: '每天' },
              { value: 'week', label: '每周' },
            ]}
          />
          <TextField label="名称" defaultValue={error ? '' : '阅读半小时'} error={error} />
          <TimeField label="时间" value={time} onValueChange={setTime} />
        </div>
      </Panel>
    </>
  );
}

export const 默认: Story = {
  render: function Render() {
    const [sort, setSort] = useState('updated');
    return (
      <div className="flex flex-wrap items-center gap-3">
        <Confirm />
        <Edit />
        <Menu
          label="更多操作"
          align="start"
          items={actions}
          trigger={
            <IconButton label="更多操作">
              <Icon as={Ellipsis} />
            </IconButton>
          }
        />
        <Select label="排序方式" value={sort} onValueChange={setSort} options={[{ value: 'updated', label: '最近更新' }, { value: 'title', label: '标题' }]} />
        <Tooltip label="搜索" shortcut="Ctrl+F">
          <IconButton label="搜索">
            <Icon as={Search} />
          </IconButton>
        </Tooltip>
        <Popover
          label="保留说明"
          trigger={
            <IconButton label="保留说明">
              <Icon as={Info} />
            </IconButton>
          }
        >
          <p className="max-w-60 text-pc-body">此处的笔记保留 30 天，之后永久删除</p>
        </Popover>
      </div>
    );
  },
};
export const 按压: Story = { render: () => <Confirm />, parameters: { pseudo: { active: true } } };
export const 聚焦: Story = { render: () => <Confirm startOpen />, parameters: { pseudo: { focusVisible: ['[role=alertdialog] button'] } } };
export const 选中: Story = {
  render: () => (
    <div className="pb-72">
      <Menu label="更多操作" align="start" items={actions} trigger={<Button>更多操作</Button>} />
    </div>
  ),
};
export const 禁用: Story = { render: () => <Button disabled>删除笔记</Button> };
export const 加载: Story = { render: () => <Confirm startOpen loading /> };
export const 报错: Story = { render: () => <Edit startOpen error="名称不能为空" /> };
export const 空: Story = { render: () => <Select label="文件夹" value={undefined} placeholder="未选择" onValueChange={() => undefined} options={[]} /> };
export const 普通确认: Story = { render: () => <Confirm startOpen danger={false} /> };
export const 面板: Story = { render: () => <Edit startOpen /> };
export const 未保存的面板: Story = { render: () => <Edit startOpen dirty /> };
export const 右键菜单: Story = {
  render: () => (
    <ContextMenu label="笔记操作" items={actions}>
      <div>
        <ListGroup>
          <ListRow title="城市步行路线" summary="11月28日 ｜ 860 字" onSelect={() => undefined} />
        </ListGroup>
      </div>
    </ContextMenu>
  ),
};
/** 四个角与中间各放一个锚点，检查翻转、平移、边缘留白与箭头。 */
export const 定位: Story = {
  parameters: { layout: 'fullscreen' },
  render: () => (
    <div className="relative h-dvh w-full">
      {[
        ['左上', 'top-2 left-2'],
        ['右上', 'top-2 right-2'],
        ['左下', 'bottom-2 left-2'],
        ['右下', 'right-2 bottom-2'],
        ['居中', 'top-1/2 left-1/2 -translate-1/2'],
      ].map(([name, place]) => (
        <div key={name} className={`absolute ${place}`}>
          <Popover label={`${name}气泡`} trigger={<Button>{name}</Button>}>
            <p className="w-60 text-pc-body">仅在连接 Wi-Fi 时同步附件</p>
          </Popover>
        </div>
      ))}
    </div>
  ),
};
