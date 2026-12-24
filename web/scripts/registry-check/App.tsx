import { BookOpen, Settings } from 'lucide-react'
import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Chart } from '@/components/ui/chart'
import { Switch } from '@/components/ui/controls'
import { ConfirmDialog } from '@/components/ui/dialog'
import { TextField } from '@/components/ui/field'
import { ListGroup, ListRow } from '@/components/ui/list'
import { Menu, Select } from '@/components/ui/menu'
import { Panel } from '@/components/ui/panel'
import { Tooltip } from '@/components/ui/popover'
import { AppShell, Page } from '@/components/ui/shell'
import { NumberTicker } from '@/components/ui/showcase'
import { SortableList } from '@/components/ui/sortable-list'
import { TimeField } from '@/components/ui/time-field'
import { Toaster, toast } from '@/components/ui/toaster'

export default function App() {
  const [time, setTime] = useState({ hour: 21, minute: 30 })
  const [items, setItems] = useState([
    { id: 'a', label: '城市步行路线' },
    { id: 'b', label: '周末书单' },
  ])
  const [panel, setPanel] = useState(false)
  const [ask, setAsk] = useState(false)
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
        onNavigate={() => undefined}
      >
        <Page title="笔记">
          <div className="flex flex-col gap-4">
            <p>
              已记录 <NumberTicker value={1284} /> 篇
            </p>
            <ListGroup>
              <ListRow title="自动同步" trailing={<Switch aria-label="自动同步" defaultChecked />} />
            </ListGroup>
            <TextField label="名称" defaultValue="周末书单" />
            <TimeField label="提醒时间" value={time} onValueChange={setTime} />
            <Select label="排序方式" value="updated" onValueChange={() => undefined} options={[{ value: 'updated', label: '最近更新' }]} />
            <SortableList label="笔记本" items={items} onReorder={setItems} renderItem={(item) => item.label} />
            <Chart title="阅读时长" summary="本周共 32 分钟" xKey="day" data={[{ day: '周一', minutes: 32 }]} series={[{ key: 'minutes', label: '本周', type: 'bar' }]} />
            <div className="flex gap-3">
              <Tooltip label="新建提醒">
                <Button variant="primary" onClick={() => setPanel(true)}>
                  新建提醒
                </Button>
              </Tooltip>
              <Button onClick={() => toast.success('已保存')}>保存</Button>
              <Button onClick={() => setAsk(true)}>删除笔记</Button>
              <Menu label="更多操作" trigger={<Button>更多</Button>} items={[{ label: '删除', danger: true, onSelect: () => setAsk(true) }]} />
            </div>
          </div>
        </Page>
      </AppShell>
      <Panel open={panel} onOpenChange={setPanel} title="新建提醒" onDone={() => setPanel(false)}>
        <TimeField label="时间" value={time} onValueChange={setTime} />
      </Panel>
      <ConfirmDialog open={ask} onOpenChange={setAsk} title="要删除 1 篇笔记吗？" description="删除后在“最近删除”中保留 30 天" actionLabel="删除" danger onAction={() => setAsk(false)} />
      <Toaster />
    </>
  )
}
