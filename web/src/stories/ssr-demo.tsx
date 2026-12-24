import { BookOpen, Settings } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Chart } from '@/components/ui/chart';
import { Checkbox, Segmented, Switch } from '@/components/ui/controls';
import { ConfirmDialog } from '@/components/ui/dialog';
import { SearchField, TextField } from '@/components/ui/field';
import { ListGroup, ListRow } from '@/components/ui/list';
import { Menu, Select } from '@/components/ui/menu';
import { Panel } from '@/components/ui/panel';
import { Popover, Tooltip } from '@/components/ui/popover';
import { AppShell, Page } from '@/components/ui/shell';
import { BlurFade, NumberTicker } from '@/components/ui/showcase';
import { SortableList } from '@/components/ui/sortable-list';
import { TimeField } from '@/components/ui/time-field';
import { Toaster } from '@/components/ui/toaster';

const none = () => undefined;

/** 服务端渲染与水合检查用的整页：每个组件取首屏会出现的状态。 */
export function SsrDemo() {
  return (
    <>
      <AppShell
        label="主导航"
        title="拾页"
        items={[
          { id: 'notes', label: '笔记', icon: BookOpen },
          { id: 'settings', label: '设置', icon: Settings },
        ]}
        current="notes"
        onNavigate={none}
      >
        <Page title="笔记">
          <BlurFade>
            <p>
              已记录 <NumberTicker value={1284} /> 篇
            </p>
          </BlurFade>
          <ListGroup title="同步">
            <ListRow title="自动同步" trailing={<Switch aria-label="自动同步" defaultChecked />} />
          </ListGroup>
          <TextField label="名称" defaultValue="周末书单" />
          <SearchField label="搜索笔记" value="" onValueChange={none} />
          <TimeField label="提醒时间" value={{ hour: 21, minute: 30 }} onValueChange={none} />
          <Select label="排序方式" value="updated" onValueChange={none} options={[{ value: 'updated', label: '最近更新' }]} />
          <Segmented label="统计范围" value="week" onValueChange={none} options={[{ value: 'week', label: '周' }, { value: 'month', label: '月' }]} />
          <Checkbox aria-label="全选" />
          <Tooltip label="搜索">
            <Button>搜索</Button>
          </Tooltip>
          <Popover label="保留说明" trigger={<Button>说明</Button>}>
            保留 30 天
          </Popover>
          <Menu label="更多操作" trigger={<Button>更多</Button>} items={[{ label: '删除', danger: true, onSelect: none }]} />
          <SortableList label="笔记本" items={[{ id: 'a', label: '城市步行路线' }, { id: 'b', label: '周末书单' }]} onReorder={none} renderItem={(item) => item.label} />
          <Chart title="阅读时长" summary="本周共 32 分钟" xKey="day" data={[{ day: '周一', minutes: 32 }]} series={[{ key: 'minutes', label: '本周', type: 'bar' }]} />
        </Page>
      </AppShell>
      <Panel open={false} onOpenChange={none} title="新建提醒">
        内容
      </Panel>
      <ConfirmDialog open={false} onOpenChange={none} title="要删除 1 篇笔记吗？" actionLabel="删除" onAction={none} danger />
      <Toaster />
    </>
  );
}
