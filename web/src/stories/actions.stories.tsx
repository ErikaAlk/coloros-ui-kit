import type { Meta, StoryObj } from '@storybook/react-vite';
import { Bell, Bookmark, Heart, Plus, Search, Share2, Trash2 } from 'lucide-react';
import { useState } from 'react';
import { Button, IconButton } from '@/components/ui/button';
import { Chip, Segmented, Switch } from '@/components/ui/controls';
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
