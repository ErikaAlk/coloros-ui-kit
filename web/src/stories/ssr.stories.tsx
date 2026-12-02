import type { Meta, StoryObj } from '@storybook/react-vite';
import { useEffect, useRef, useState } from 'react';
import { hydrateRoot } from 'react-dom/client';
import { renderToString } from 'react-dom/server';
import { SsrDemo } from './ssr-demo';

const meta: Meta = { title: '工程/服务端渲染', parameters: { layout: 'fullscreen' } };
export default meta;
type Story = StoryObj;

/** 先按服务端的方式渲染成 HTML，再在同一份 HTML 上水合，记录不一致与报错。 */
function Hydrate() {
  const host = useRef<HTMLDivElement>(null);
  const [result, setResult] = useState('正在检查');
  useEffect(() => {
    const el = host.current;
    if (!el) return;
    const errors: string[] = [];
    el.innerHTML = renderToString(<SsrDemo />);
    const root = hydrateRoot(el, <SsrDemo />, {
      onRecoverableError: (error) => errors.push(String(error)),
      onCaughtError: (error) => errors.push(String(error)),
      onUncaughtError: (error) => errors.push(String(error)),
    });
    const timer = setTimeout(() => setResult(errors.length ? `水合出错：${errors.join('；')}` : '水合一致'), 500);
    return () => {
      clearTimeout(timer);
      setTimeout(() => root.unmount());
    };
  }, []);
  return (
    <>
      <p data-testid="hydration" className="p-4 text-d-meta text-label2">
        {result}
      </p>
      <div ref={host} />
    </>
  );
}

export const 水合: Story = { render: () => <Hydrate /> };
