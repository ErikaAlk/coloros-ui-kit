import type { Meta, StoryObj } from '@storybook/react-vite';
import { useEffect, useState } from 'react';
import { Button } from '@/components/ui/button';
import { ProgressBar, Skeleton, Spinner } from '@/components/ui/progress';
import { Toaster, toast } from '@/components/ui/toaster';

const meta: Meta = { title: '反馈/轻提示与进度' };
export default meta;
type Story = StoryObj;

const wait = (ms: number) => new Promise<void>((done) => setTimeout(done, ms));
const fail = async (ms: number) => {
  await wait(ms);
  throw new Error('offline');
};
const text = { loading: '正在同步…', success: '已同步', error: '同步失败，请稍后重试' };

function Toasts({ floatingBar = false }: { floatingBar?: boolean }) {
  return (
    <>
      <div className="flex flex-wrap gap-3">
        <Button onClick={() => toast.show('笔记已恢复至原笔记本')}>普通</Button>
        <Button onClick={() => toast.show('已归档 3 篇笔记', { action: { label: '撤销', onClick: () => toast.show('已撤销') } })}>带操作</Button>
        <Button onClick={() => toast.success('已保存')}>成功</Button>
        <Button onClick={() => toast.error('无法连接服务器', { description: '请检查网络或稍后重试' })}>失败</Button>
        <Button onClick={() => toast.promise(wait(1200), text)}>同步成功</Button>
        <Button onClick={() => void toast.promise(fail(1200), text).catch(() => undefined)}>同步失败</Button>
        <Button
          onClick={() => {
            for (const name of ['一', '二', '三']) toast.show(`第${name}条通知`, { id: `常驻${name}`, duration: Number.POSITIVE_INFINITY });
          }}
        >
          常驻三条
        </Button>
        <Button onClick={() => ['一', '二', '三'].forEach((name) => toast.dismiss(`常驻${name}`))}>关闭常驻</Button>
        <Button
          onClick={() => {
            for (const name of ['一', '二', '三']) toast.show(`已归档第${name}组`, { duration: Number.POSITIVE_INFINITY, action: { label: `撤销${name}`, onClick: () => undefined } });
          }}
        >
          常驻带操作
        </Button>
      </div>
      <Toaster floatingBar={floatingBar} />
    </>
  );
}

function Opened({ run }: { run: () => void }) {
  useEffect(() => {
    toast.dismiss();
    const timer = setTimeout(run, 50);
    return () => clearTimeout(timer);
  }, [run]);
  return <Toaster />;
}

const forever = { duration: Number.POSITIVE_INFINITY };
const showAction = () => void toast.show('已归档 3 篇笔记', { ...forever, action: { label: '撤销', onClick: () => undefined } });
const showError = () => void toast.error('无法连接服务器', { ...forever, description: '请检查网络或稍后重试' });
const showLoading = () => void toast.loading('正在同步…');
const showStack = () => {
  for (const name of ['一', '二', '三', '四']) toast.show(`第${name}条通知`, forever);
};

export const 默认: Story = { render: () => <Toasts /> };
export const 按压: Story = { render: () => <Toasts />, parameters: { pseudo: { active: true } } };
export const 聚焦: Story = { render: () => <Opened run={showAction} />, parameters: { pseudo: { focusVisible: ['[data-sonner-toast] button'] } } };
export const 选中: Story = { name: '选中（带操作）', render: () => <Opened run={showAction} /> };
export const 加载: Story = { render: () => <Opened run={showLoading} /> };
export const 报错: Story = { render: () => <Opened run={showError} /> };
export const 堆叠: Story = { render: () => <Opened run={showStack} /> };
export const 避让悬浮底栏: Story = { render: () => <Toasts floatingBar /> };
export const 空: Story = { render: () => <Toaster /> };

declare global {
  interface Window {
    coToast?: typeof toast;
    coToaster?: (mounted: boolean) => void;
  }
}

/** 验收脚本通过 window.coToast 直接调用公开接口，通过 window.coToaster 卸载或重新挂载容器，检查回调与计时的边界情况。 */
function Programmatic() {
  const [mounted, setMounted] = useState(true);
  useEffect(() => {
    window.coToast = toast;
    window.coToaster = setMounted;
    return () => {
      toast.dismiss();
      delete window.coToast;
      delete window.coToaster;
    };
  }, []);
  return mounted ? <Toaster /> : null;
}
export const 程序调用: Story = { render: () => <Programmatic /> };
export const 禁用: Story = {
  render: () => (
    <Button disabled onClick={() => toast.show('已保存')}>
      保存
    </Button>
  ),
};
export const 进度: Story = {
  render: function Render() {
    const [value, setValue] = useState(64);
    return (
      <div className="flex max-w-sm flex-col gap-6">
        <div className="flex items-center gap-6">
          <Spinner />
          <Spinner size="large" />
        </div>
        <ProgressBar aria-label="上传进度" value={value} />
        <Button onClick={() => setValue((value + 12) % 101)}>继续上传</Button>
        <div className="flex flex-col gap-2">
          <Skeleton className="h-4 w-3/5" />
          <Skeleton className="h-3 w-2/5" />
        </div>
      </div>
    );
  },
};
