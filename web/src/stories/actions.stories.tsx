import type { Meta, StoryObj } from '@storybook/react-vite';
import { Bell, Bookmark, Heart, Plus, Search, Share2, Trash2 } from 'lucide-react';
import { useState } from 'react';
import { Button, IconButton } from '@/components/ui/button';
import { Checkbox, Chip, Segmented, Switch } from '@/components/ui/controls';
import { Icon } from '@/components/ui/icon';

const meta: Meta = { title: '操作/按钮' };
export default meta;
type Story = StoryObj;

const Row = ({ children }: { children: React.ReactNode }) => <div className="flex flex-wrap items-center gap-3">{children}</div>;

const All = (props: { disabled?: boolean }) => (
  <div className="flex flex-col gap-4">
    <Row>
      <Button variant="primary" {...props}>
        保存
      </Button>
      <Button {...props}>取消</Button>
      <Button variant="danger" {...props}>
        删除
      </Button>
      <Button variant="text" {...props}>
        去设置
      </Button>
    </Row>
    <Row>
      <Button size="small" {...props}>
        重试
      </Button>
      <Button {...props}>
        <Icon as={Plus} size="inline" />
        新建笔记
      </Button>
      <IconButton label="搜索" {...props}>
        <Icon as={Search} />
      </IconButton>
      <IconButton label="分享" {...props}>
        <Icon as={Share2} />
      </IconButton>
    </Row>
  </div>
);

export const 默认: Story = { render: () => <All /> };
export const 悬停: Story = { render: () => <All />, parameters: { pseudo: { hover: true } } };
export const 按压: Story = { render: () => <All />, parameters: { pseudo: { active: true } } };
export const 聚焦: Story = { render: () => <All />, parameters: { pseudo: { focusVisible: ['button'] } } };
export const 禁用: Story = { render: () => <All disabled /> };
export const 加载: Story = {
  render: () => (
    <Row>
      <Button variant="primary" loading>
        保存
      </Button>
      <Button loading>同步</Button>
    </Row>
  ),
};
export const 选中: Story = {
  name: '选中',
  render: function Render() {
    const [on, setOn] = useState(true);
    return (
      <IconButton label="收藏" aria-pressed={on} onClick={() => setOn(!on)}>
        <Icon as={Bookmark} filled={on} />
      </IconButton>
    );
  },
};

export const 图标尺寸: Story = {
  render: () => (
    <Row>
      {(['toolbar', 'desktop', 'menu', 'inline', 'mini'] as const).map((size) => (
        <span key={size} className="flex items-center gap-3">
          <Icon as={Bell} size={size} />
          <Icon as={Heart} size={size} filled />
          <Icon as={Trash2} size={size} />
        </span>
      ))}
    </Row>
  ),
};

const themes = [
  ['', '蓝'],
  ['orange', '橙'],
  ['single-first', '单色一'],
  ['single-second', '单色二'],
  ['single-third', '单色三'],
  ['single-fourth', '单色四'],
  ['single-fifth', '单色五'],
  ['single-sixth', '单色六'],
  ['single-seventh', '单色七'],
  ['single-eighth', '单色八'],
  ['single-ninth', '单色九'],
  ['single-tenth', '单色十'],
] as const;

/** 每个主题色的主按钮、勾选框与主题色文字。 */
export const 主题色: Story = {
  render: () => (
    <ul className="m-0 flex list-none flex-col gap-3 p-0">
      {themes.map(([id, name]) => (
        <li key={id} data-theme-color={id} className="flex items-center gap-3">
          <span className="w-12 shrink-0 text-d-meta text-label2">{name}</span>
          <Button variant="primary">保存</Button>
          <Checkbox aria-label={`${name}，全选`} defaultChecked />
          <Button variant="text" size="small">
            去设置
          </Button>
        </li>
      ))}
    </ul>
  ),
};
export const 开关与标签: Story = {
  render: function Render() {
    const [tab, setTab] = useState('week');
    const [chips, setChips] = useState(['文章']);
    return (
      <div className="flex max-w-sm flex-col gap-4">
        <Row>
          <Switch aria-label="自动同步" defaultChecked />
          <Switch aria-label="仅 Wi-Fi" />
          <Switch aria-label="后台刷新" disabled />
        </Row>
        <Segmented
          label="统计范围"
          value={tab}
          onValueChange={setTab}
          options={[
            { value: 'day', label: '日' },
            { value: 'week', label: '周' },
            { value: 'month', label: '月' },
          ]}
        />
        <Row>
          {['文章', '播客', '视频'].map((name) => (
            <Chip key={name} selected={chips.includes(name)} onClick={() => setChips(chips.includes(name) ? chips.filter((item) => item !== name) : [...chips, name])}>
              {name}
            </Chip>
          ))}
          <Chip disabled>书籍</Chip>
        </Row>
      </div>
    );
  },
};
