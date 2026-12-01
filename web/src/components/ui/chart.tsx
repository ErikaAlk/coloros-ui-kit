import { Area, Bar, CartesianGrid, ComposedChart, Line, Rectangle, ResponsiveContainer, Tooltip, XAxis, YAxis, type BarShapeProps } from 'recharts';
import { useId, useMemo, type ReactNode } from 'react';
import { CoTokens } from '@/lib/coloros/tokens.g';
import { useCoReducedMotion } from '@/lib/motion';
import { cn } from '@/lib/utils';
import { Button } from './button';
import { EmptyState } from './list';
import { Skeleton } from './progress';

const C = CoTokens.chart;

export type ChartSeries = {
  key: string;
  label: string;
  type?: 'line' | 'bar' | 'area';
  /** accent：主题色，一张图最多一条；muted：对照；数字：第几个分类色。 */
  role?: 'accent' | 'muted' | 1 | 2 | 3 | 4 | 5;
};

export type ChartPoint = Record<string, string | number | null>;

const color = (role: ChartSeries['role'] = 'accent') => (role === 'accent' ? 'var(--co-color-primary)' : role === 'muted' ? 'var(--co-chart-muted)' : `var(--co-chart-category${role})`);
/** 分类色之外再用线型区分，不只靠颜色。 */
const dash = (index: number) => [undefined, '6 4', '2 3', '10 4 2 4', '1 4'][index % 5];

export type ChartProps = {
  /** 图表标题，同时是读屏名称。 */
  title: string;
  /** 一句话结论：读屏先读它。 */
  summary: string;
  data: readonly ChartPoint[];
  xKey: string;
  xLabel?: string;
  /** 柱状图里要强调的那一项（xKey 的值），例如今天。 */
  highlight?: string | number;
  series: readonly ChartSeries[];
  format?: (value: number) => string;
  state?: 'ready' | 'loading' | 'empty' | 'error';
  emptyTitle?: string;
  onRetry?: () => void;
  action?: ReactNode;
  className?: string;
};

/** 图表：默认一条主题色系列；柱状图整体用中性色，只把 highlight 那一根上主题色。坐标轴、气泡、空与加载状态见 spec 12 §8。 */
export function Chart({ title, summary, data, xKey, xLabel = '类别', highlight, series, format = (value) => value.toLocaleString('zh-CN'), state = 'ready', emptyTitle = '无数据', onRetry, action, className }: ChartProps) {
  const id = useId();
  const reduced = useCoReducedMotion();
  const many = series.length > 1;
  const rows = useMemo(() => [...data], [data]);
  const ready = state === 'ready' && data.length > 0;
  const motion = { isAnimationActive: false, animationDuration: reduced ? 0 : C.change } as const;
  return (
    <figure data-slot="chart" aria-labelledby={`${id}-title`} aria-describedby={`${id}-summary`} className={cn('@container m-0 flex w-full flex-col gap-2', className)}>
      <figcaption className="flex items-start justify-between gap-4">
        <div className="min-w-0">
          <div id={`${id}-title`} className="text-d-title text-label1">
            {title}
          </div>
          <div id={`${id}-summary`} className="text-d-meta text-label2">
            {summary}
          </div>
        </div>
        {action}
      </figcaption>
      <div className="h-(--co-chart-height-compact) w-full @medium:h-(--co-chart-height-medium) @expanded:h-(--co-chart-height-expanded)">
        {state === 'loading' ? (
          <div role="status" className="flex h-full items-end gap-2 pb-6">
            <span className="sr-only">正在加载图表</span>
            {Array.from({ length: C.skeletonBars }, (_, i) => (
              <Skeleton key={i} className="flex-1 rounded-xs" style={{ height: `${35 + ((i * 37) % 55)}%` }} />
            ))}
          </div>
        ) : state === 'error' ? (
          <EmptyState className="h-full min-h-0 pb-0" title="图表加载失败" description="请稍后重试" action={onRetry ? <Button onClick={onRetry}>重试</Button> : undefined} />
        ) : !ready ? (
          <EmptyState className="h-full min-h-0 pb-0" title={emptyTitle} />
        ) : (
          <ResponsiveContainer width="100%" height="100%">
            <ComposedChart data={rows} margin={{ top: C.axisGap, right: 4, bottom: 0, left: 0 }} accessibilityLayer title={title}>
              <CartesianGrid vertical={false} stroke="var(--co-color-divider)" strokeWidth={C.grid} />
              <XAxis dataKey={xKey} tickLine={false} axisLine={false} tickMargin={C.axisGap} minTickGap={24} tick={{ fontSize: 'var(--co-chart-axis-text)', fill: 'var(--co-color-label2)' }} />
              <YAxis
                width="auto"
                tickCount={C.ticks}
                tickLine={false}
                axisLine={false}
                tickMargin={C.axisGap}
                tickFormatter={(value: number) => format(value)}
                tick={{ fontSize: 'var(--co-chart-axis-text)', fill: 'var(--co-color-label2)' }}
              />
              <Tooltip
                isAnimationActive={false}
                offset={C.tooltipGap}
                cursor={{ fill: 'var(--co-color-fill4)', stroke: 'var(--co-color-divider)' }}
                content={({ active, payload, label }) =>
                  active && payload?.length ? (
                    <div className="max-w-(--co-chart-tooltip-max) rounded-[var(--co-chart-tooltip-radius)] bg-surface-top px-3 py-2 shadow-floating">
                      <div className="text-pc-meta text-label2">{label}</div>
                      {payload.map((entry) => (
                        <div key={String(entry.dataKey)} className="flex items-center gap-2 text-pc-body">
                          <span aria-hidden className="size-(--co-chart-legend-mark) shrink-0 rounded-full" style={{ background: entry.color }} />
                          <span className="min-w-0 flex-1 truncate text-label2">{entry.name}</span>
                          <span className="text-label1 tabular-nums">{format(Number(entry.value))}</span>
                        </div>
                      ))}
                    </div>
                  ) : null
                }
              />
              {series.map((item, index) => {
                const stroke = color(item.role);
                if (item.type === 'bar') {
                  const accent = (item.role ?? 'accent') === 'accent';
                  return (
                    <Bar
                      key={item.key}
                      dataKey={item.key}
                      name={item.label}
                      fill={accent ? 'var(--co-chart-muted)' : stroke}
                      maxBarSize={C.barMax}
                      shape={(bar: BarShapeProps) => <Rectangle {...bar} radius={[C.barRadius, C.barRadius, 0, 0]} fill={accent && (bar.payload as ChartPoint)[xKey] === highlight ? stroke : bar.fill} />}
                      {...motion}
                    />
                  );
                }
                if (item.type === 'area') {
                  return <Area key={item.key} type="monotone" dataKey={item.key} name={item.label} stroke={stroke} strokeWidth={C.line} fill={stroke} fillOpacity={C.areaAlpha} dot={false} {...motion} />;
                }
                return (
                  <Line
                    key={item.key}
                    type="monotone"
                    dataKey={item.key}
                    name={item.label}
                    stroke={stroke}
                    strokeWidth={C.line}
                    strokeDasharray={many ? dash(index) : undefined}
                    strokeLinecap="round"
                    dot={false}
                    activeDot={{ r: C.dot, stroke: 'var(--co-color-surface)', strokeWidth: C.dotRing }}
                    {...motion}
                  />
                );
              })}
            </ComposedChart>
          </ResponsiveContainer>
        )}
      </div>
      {many && ready ? (
        <ul className="m-0 flex list-none flex-wrap gap-x-(--co-chart-legend-gap) gap-y-1 p-0">
          {series.map((item, index) => (
            <li key={item.key} className="flex items-center gap-2 text-pc-meta text-label2">
              <svg aria-hidden width="20" height="8" className="shrink-0">
                {item.type === 'bar' ? <rect width="8" height="8" x="6" rx="2" fill={color(item.role)} /> : <line x1="1" x2="19" y1="4" y2="4" stroke={color(item.role)} strokeWidth={C.line} strokeDasharray={dash(index)} strokeLinecap="round" />}
              </svg>
              {item.label}
            </li>
          ))}
        </ul>
      ) : null}
      {ready ? (
        <table className="sr-only">
          <caption>{title}</caption>
          <thead>
            <tr>
              <th scope="col">{xLabel}</th>
              {series.map((item) => (
                <th key={item.key} scope="col">
                  {item.label}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rows.map((point) => (
              <tr key={String(point[xKey])}>
                <th scope="row">{point[xKey]}</th>
                {series.map((item) => (
                  <td key={item.key}>{point[item.key] == null ? '无' : format(Number(point[item.key]))}</td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
    </figure>
  );
}
