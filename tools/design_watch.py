"""设计情报追踪：抓取 research/watch.json 里的来源，和上次的快照比对，把有变化的写成报告。

用法：python tools/design_watch.py            抓取、比对、写报告、更新状态
      python tools/design_watch.py --dry      只抓取比对并打印，不写任何文件
      python tools/design_watch.py --only id1,id2

只做「发现」这一步：报告列出哪些来源变了、变了哪几行，由人（或 Claude）去读原文、写候选记录。
它不会改 spec、token 或组件。流程见 research/README.md。

- 状态（哈希、最后变化时间）在 research/watch-state.json，进仓库，换机器也能接着比。
- 正文快照在 research/.cache/（不进仓库），只用来算差异；第一次运行没有快照，只记基线。
- kind=manual 的来源（需要登录或纯前端渲染、抓不到正文的）不抓取，只在报告里按周期提醒去人工看。
- 只用标准库。来源可以配 fallback（备用地址，如国内镜像），都失败才记为「抓取失败」，不影响其他来源。
"""
import argparse
import datetime as dt
import os
import difflib
import gzip
import hashlib
import html
import json
import re
import sys
import urllib.request
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WATCH = ROOT / "research" / "watch.json"
# 定时任务（tools/design_watch_job.sh）把状态和报告放在单独的 design-watch 分支，用环境变量指过去
STATE = Path(os.environ.get("DESIGN_WATCH_STATE", ROOT / "research" / "watch-state.json"))
CACHE = Path(os.environ.get("DESIGN_WATCH_CACHE", ROOT / "research" / ".cache"))
REPORTS = Path(os.environ.get("DESIGN_WATCH_REPORTS", ROOT / "research" / "reports"))
UA = "Mozilla/5.0 (compatible; design-watch/1.0)"
TIMEOUT = 30
MAX_DIFF_LINES = 30


def fetch(url):
    # 明确要不压缩的正文：有的 CDN（从 rocky33 访问 oppo.com 时）不管请求头照样压缩，urllib 不会自己解
    req = urllib.request.Request(url, headers={"User-Agent": UA, "Accept": "text/html,application/xhtml+xml,text/plain,*/*",
                                               "Accept-Encoding": "identity"})
    with urllib.request.urlopen(req, timeout=TIMEOUT) as r:
        raw = r.read()
        enc = (r.headers.get("Content-Encoding") or "").lower()
        charset = r.headers.get_content_charset() or "utf-8"
    if enc == "gzip" or raw[:2] == b"\x1f\x8b":
        raw = gzip.decompress(raw)
    elif enc == "deflate":
        raw = zlib.decompress(raw)
    elif enc and enc != "identity":
        raise ValueError(f"服务器返回 {enc} 压缩，标准库解不了")
    text = raw.decode(charset, errors="replace")
    # 解出来还是二进制（替换字符太多）就当失败，不把乱码写进报告
    if text and text.count("\ufffd") / len(text) > 0.01:
        raise ValueError("正文不是文本（可能是未声明的压缩）")
    return text


def fetch_any(urls):
    """依次试主地址和备用地址（如国内镜像），每个地址失败后重试一次；全部失败抛出最后一个错误。
    rocky33 在国内，developer.android.com 常超时，备用地址用官方镜像 developer.android.google.cn。"""
    err = None
    for url in urls:
        for _ in range(2):
            try:
                return fetch(url)
            except Exception as e:
                err = e
    raise err


def normalize(text, kind):
    """把页面变成稳定的纯文本行：去脚本样式和标签、合并空白。atom 只留条目标题与更新时间。"""
    if kind == "atom":
        # 逐条取：GitHub 的 feed 里 <updated> 在 <title> 前面，跨条目匹配会把标题配错日期
        rows = []
        for entry in re.findall(r"<entry>(.*?)</entry>", text, re.S):
            t = re.search(r"<title[^>]*>(.*?)</title>", entry, re.S)
            u = re.search(r"<updated>(.*?)</updated>", entry, re.S)
            rows.append(f"{u.group(1) if u else '?'}  {html.unescape(t.group(1)).strip() if t else '?'}")
        return "\n".join(rows)
    if kind == "html":
        text = re.sub(r"(?is)<(script|style|noscript|svg)\b.*?</\1>", " ", text)
        text = re.sub(r"(?i)<br\s*/?>|</(p|div|li|h[1-6]|tr|section|article)>", "\n", text)
        text = re.sub(r"<[^>]+>", " ", text)
        text = html.unescape(text)
    lines = (re.sub(r"[ \t ]+", " ", ln).strip() for ln in text.splitlines())
    return "\n".join(ln for ln in lines if ln)


def extract(text, pattern):
    """只关心页面一部分时（比如更新记录表），用正则截出来，第一个分组或整段匹配。"""
    if not pattern:
        return text
    m = re.search(pattern, text, re.S)
    if not m:
        return text
    return m.group(1) if m.groups() else m.group(0)


def due(source, st, today):
    """manual 来源按 cadence 提醒（daily / weekly / monthly / quarterly），从上次人工看过或上次提醒算起，每个周期只提醒一次。"""
    days = {"daily": 1, "weekly": 7, "monthly": 30, "quarterly": 91}[source.get("cadence", "monthly")]
    seen = [dt.date.fromisoformat(st[k]) for k in ("reviewed", "reminded") if st.get(k)]
    return not seen or (today - max(seen)).days >= days


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry", action="store_true")
    ap.add_argument("--only", default="")
    args = ap.parse_args()
    only = {s for s in args.only.split(",") if s}

    sources = json.loads(WATCH.read_text(encoding="utf-8"))["sources"]
    state = json.loads(STATE.read_text(encoding="utf-8")) if STATE.exists() else {}
    today = dt.date.today()
    changed, new, failed, reminders = [], [], [], []

    for s in sources:
        sid = s["id"]
        if only and sid not in only:
            continue
        st = state.setdefault(sid, {})
        if s["kind"] == "manual":
            if due(s, st, today):
                reminders.append(s)
                st["reminded"] = today.isoformat()
            continue
        try:
            body = extract(normalize(fetch_any([s["url"], *s.get("fallback", [])]), s["kind"]), s.get("extract"))
        except Exception as e:  # 网络、编码、HTTP 错误都算抓取失败
            failed.append((s, f"{type(e).__name__}: {e}"))
            st["lastError"] = f"{today}: {type(e).__name__}"
            continue
        digest = hashlib.sha256(body.encode("utf-8")).hexdigest()
        snap = CACHE / f"{sid}.txt"
        if "hash" not in st:
            new.append(s)
        elif st["hash"] != digest:
            old = snap.read_text(encoding="utf-8").splitlines() if snap.exists() else []
            diff = [ln for ln in difflib.unified_diff(old, body.splitlines(), lineterm="", n=0) if not ln.startswith(("---", "+++", "@@"))]
            changed.append((s, diff))
            st["changed"] = today.isoformat()
        st["hash"] = digest
        st["checked"] = today.isoformat()
        st.pop("lastError", None)
        if not args.dry:
            CACHE.mkdir(parents=True, exist_ok=True)
            snap.write_text(body, encoding="utf-8", newline="\n")

    report = render(today, changed, new, failed, reminders)
    print(report)
    if args.dry:
        return
    STATE.write_text(json.dumps(state, ensure_ascii=False, indent=2, sort_keys=True) + "\n", encoding="utf-8", newline="\n")
    if changed or failed or reminders:
        REPORTS.mkdir(parents=True, exist_ok=True)
        out = REPORTS / f"watch-{today.isoformat()}.md"
        out.write_text(report, encoding="utf-8", newline="\n")
        print(f"\n报告已写入 {out}")


def render(today, changed, new, failed, reminders):
    out = [f"# 设计情报追踪 {today.isoformat()}", "",
           "只列出变化，不做判断。值得纳入的按 research/README.md 写候选记录，再走评估。", ""]
    if changed:
        out += ["## 有变化", ""]
        for s, diff in changed:
            out += [f"### {s['name']}", "", f"- 来源：<{s['url']}>", f"- 关注点：{s.get('watchFor', '—')}", ""]
            if diff:
                shown = diff[:MAX_DIFF_LINES]
                out += ["```diff", *[ln[:200] for ln in shown], "```"]
                if len(diff) > MAX_DIFF_LINES:
                    out.append(f"（另有 {len(diff) - MAX_DIFF_LINES} 行差异，去原文看）")
            else:
                out.append("（没有旧快照，无法给出差异，去原文看）")
            out.append("")
    if new:
        out += ["## 新加入追踪（已记基线）", ""] + [f"- {s['name']}：<{s['url']}>" for s in new] + [""]
    if failed:
        out += ["## 抓取失败", ""] + [f"- {s['name']}：{err}" for s, err in failed] + [""]
    if reminders:
        out += ["## 需要人工查看（抓不到正文的来源）", "",
                "看完后在 research/watch-state.json 里把该来源的 `reviewed` 改成当天日期。", ""]
        out += [f"- {s['name']}（{s.get('cadence', 'monthly')}）：<{s['url']}> — {s.get('watchFor', '')}" for s in reminders] + [""]
    if not (changed or new or failed or reminders):
        out.append("全部来源没有变化。")
    return "\n".join(out) + "\n"


if __name__ == "__main__":
    main()
