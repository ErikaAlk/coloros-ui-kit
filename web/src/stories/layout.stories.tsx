import type { Meta, StoryObj } from '@storybook/react-vite';
import { BookOpen, ChartNoAxesColumn, Ellipsis, Plus, Search, Settings } from 'lucide-react';
import { useState } from 'react';
import { Button, IconButton } from '@/components/ui/button';
import { Chart } from '@/components/ui/chart';
import { Switch } from '@/components/ui/controls';
import { ConfirmDialog } from '@/components/ui/dialog';
import { SearchField } from '@/components/ui/field';
import { Icon } from '@/components/ui/icon';
import { Card, EmptyState, ListGroup, ListRow } from '@/components/ui/list';
import { Menu } from '@/components/ui/menu';
import { Tooltip } from '@/components/ui/popover';
import { Skeleton } from '@/components/ui/progress';
import { AppShell, FloatingNavBar, ListDetail, Page, Rail, Sidebar } from '@/components/ui/shell';
import { SortableList } from '@/components/ui/sortable-list';
import { Toaster, toast } from '@/components/ui/toaster';

const meta: Meta = { title: '布局/应用骨架', parameters: { layout: 'fullscreen' } };
export default meta;
type Story = StoryObj;

const nav = [
  { id: 'notes', label: '笔记', icon: BookOpen },
  { id: 'stats', label: '统计', icon: ChartNoAxesColumn },
  { id: 'settings', label: '设置', icon: Settings },
];
const notes = [
  { id: 'a', title: '长跑训练的恢复周怎么排', time: '昨天', body: '恢复周把总量降到平时的六成，保留一次短间歇，长距离改成轻松跑。睡眠和补水比配速更影响下一周的状态。' },
  { id: 'b', title: '城市步行路线', time: '11月28日', body: '从旧城门出发，沿河走到图书馆，全程 6 公里。中途两处可以休息，雨天改走骑楼一侧。' },
  { id: 'c', title: '咖啡冲煮记录', time: '11月21日', body: '15 克粉，1 比 16，92 ℃。闷蒸 35 秒后分两段注水，总时长 2 分 20 秒。' },
  { id: 'd', title: '周末书单', time: '11月16日', body: '两本散文，一本城市规划，一本数学科普。' },
];
const week = ['周一', '周二', '周三', '周四', '周五', '周六', '周日'].map((day, i) => ({ day, minutes: [32, 45, 28, 60, 52, 88, 74][i] ?? 0 }));

function Notes({ state = 'ready' }: { state?: 'ready' | 'loading' | 'empty' | 'error' }) {
  const [current, setCurrent] = useState<string>();
  const [query, setQuery] = useState('');
  const [ask, setAsk] = useState(false);
  const shown = notes.filter((note) => note.title.includes(query));
  const note = notes.find((item) => item.id === current);
  const list = (
    <Page
      title="笔记"
      status={state === 'ready' ? '数据已同步到云端' : undefined}
      actions={
        <Tooltip label="新建笔记" shortcut="Ctrl+N">
          <IconButton label="新建笔记" variant="primary" onClick={() => toast.show('已新建笔记')}>
            <Icon as={Plus} />
          </IconButton>
        </Tooltip>
      }
    >
      {state === 'loading' ? (
        <div role="status" className="flex flex-col gap-4">
          <span className="sr-only">正在加载笔记</span>
          <Skeleton className="h-(--co-d-input) rounded-full" />
          <Skeleton className="h-56 rounded-[var(--co-d-card-radius)]" />
        </div>
      ) : state === 'empty' ? (
        <EmptyState title="无笔记" />
      ) : state === 'error' ? (
        <EmptyState title="无网络连接" description="请检查你的网络设置" action={<Button>重试</Button>} />
      ) : (
        <div className="flex flex-col gap-4">
          <SearchField label="搜索笔记" value={query} onValueChange={setQuery} />
          {shown.length ? (
            <ListGroup>
              {shown.map((item) => (
                <ListRow key={item.id} title={item.title} summary={`${item.time} ｜ ${item.body}`} selected={item.id === current} onSelect={() => setCurrent(item.id)} />
              ))}
            </ListGroup>
          ) : (
            <EmptyState title="无搜索结果" />
          )}
        </div>
      )}
    </Page>
  );
  return (
    <>
      <ListDetail
        label="笔记"
        placeholder="未选中笔记"
        showDetail={Boolean(note)}
        list={() => list}
        detail={
          note ? (
            <Page
              title={note.title}
              status={note.time}
              width="reading"
              actions={
                <>
                  <Button variant="text" className="expanded:hidden" onClick={() => setCurrent(undefined)}>
                    返回
                  </Button>
                  <Menu
                    label="笔记操作"
                    items={[
                      { label: '复制链接', onSelect: () => toast.show('已复制链接') },
                      { label: '删除', danger: true, onSelect: () => setAsk(true) },
                    ]}
                    trigger={
                      <IconButton label="笔记操作">
                        <Icon as={Ellipsis} />
                      </IconButton>
                    }
                  />
                </>
              }
            >
              <p className="text-pc-reading">{note.body}</p>
            </Page>
          ) : null
        }
      />
      <ConfirmDialog
        open={ask}
        onOpenChange={setAsk}
        title="要删除 1 篇笔记吗？"
        description="删除后在“最近删除”中保留 30 天"
        actionLabel="删除"
        danger
        onAction={() => {
          setAsk(false);
          toast.show('笔记已移至“最近删除”');
        }}
      />
    </>
  );
}

function Stats() {
  const [items, setItems] = useState(['文章', '播客', '视频', '书籍'].map((label) => ({ id: label, label })));
  return (
    <Page title="统计" width="workspace">
      <div className="grid gap-3 expanded:grid-cols-[2fr_1fr]">
        <Card>
          <Chart title="阅读时长" summary="本周共 379 分钟" xKey="day" xLabel="日期" highlight="周日" data={week} series={[{ key: 'minutes', label: '本周', type: 'bar' }]} format={(n) => `${n} 分钟`} />
        </Card>
        <div className="flex flex-col gap-2">
          <h2 className="px-4 text-pc-label text-label2">分类顺序</h2>
          <SortableList label="分类顺序" items={items} onReorder={setItems} renderItem={(item) => <span className="block truncate text-d-title">{item.label}</span>} />
        </div>
      </div>
    </Page>
  );
}

function Preferences() {
  return (
    <Page title="设置">
      <div className="flex flex-col gap-(--co-d-group-gap)">
        <ListGroup>
          <ListRow title="自动同步" trailing={<Switch aria-label="自动同步" defaultChecked />} />
        </ListGroup>
        <ListGroup title="阅读" footer="笔记会上传到你的云端账号，其他设备登录后可见">
          <ListRow title="字号" value="标准" onSelect={() => undefined} />
          <ListRow title="行距" value="适中" onSelect={() => undefined} />
          <ListRow title="护眼" trailing={<Switch aria-label="护眼" />} />
        </ListGroup>
        <ListGroup>
          <ListRow title="更多阅读设置" onSelect={() => undefined} />
        </ListGroup>
      </div>
    </Page>
  );
}

function App({ start = 'notes', state }: { start?: string; state?: 'ready' | 'loading' | 'empty' | 'error' }) {
  const [current, setCurrent] = useState(start);
  return (
    <>
      <AppShell label="主导航" title="拾页" items={nav} current={current} onNavigate={setCurrent}>
        {current === 'notes' ? <Notes state={state} /> : current === 'stats' ? <Stats /> : <Preferences />}
      </AppShell>
      <Toaster floatingBar />
    </>
  );
}

export const 默认: Story = { render: () => <App /> };
export const 统计: Story = { render: () => <App start="stats" /> };
export const 设置: Story = { render: () => <App start="settings" /> };
export const 加载: Story = { render: () => <App state="loading" /> };
export const 空: Story = { render: () => <App state="empty" /> };
export const 报错: Story = { render: () => <App state="error" /> };
export const 按压: Story = { render: () => <App start="settings" />, parameters: { pseudo: { active: ['[data-nav-item]'] } } };
export const 聚焦: Story = { render: () => <App start="settings" />, parameters: { pseudo: { focusVisible: ['[data-nav-item]'] } } };
export const 选中: Story = { name: '选中（导航三种形态）', render: function Render() {
  const [current, setCurrent] = useState('stats');
  const props = { label: '主导航', items: nav, current, onNavigate: setCurrent };
  return (
    <main className="flex h-dvh bg-bg-grouped">
      <div className="hidden medium:flex">
        <Sidebar {...props} label="侧栏" header={<span className="text-pc-section-title">拾页</span>} />
        <Rail {...props} label="竖栏" />
      </div>
      <FloatingNavBar {...props} label="底栏" />
    </main>
  );
} };
export const 禁用: Story = {
  render: () => (
    <main className="h-dvh">
      <Page
        title="统计"
        actions={
          <IconButton label="搜索" disabled>
            <Icon as={Search} />
          </IconButton>
        }
      >
        <EmptyState title="无统计数据" />
      </Page>
    </main>
  ),
};
