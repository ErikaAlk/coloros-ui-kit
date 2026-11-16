#!/usr/bin/env bash
# 设计情报定时任务：给 rocky33 上的 NanoMuse 例行任务调用（部署见 research/定时追踪部署.md）。
#
# 1. 取 $SOURCE_REF（默认 origin/main）最新的 watch.json 和 design_watch.py；
# 2. 状态和报告放在孤立分支 design-watch（只有 watch-state.json 和 reports/，和 main 永远不冲突）；
# 3. 有新报告或状态变化就提交并推送 design-watch。只推这一个分支，不碰 main、不改 spec 和代码。
#
# 环境变量：REPO（仓库路径，默认 /var/lib/nanomuse/workspace/coloros-ui-kit）、BRANCH（默认 design-watch）、
#           SOURCE_REF（取工具和来源清单的分支，默认 origin/main；研究分支合并前可指向 origin/feat/design-research-system）。
# 退出码：0 成功（含没有变化）；非 0 时输出最后一行说明哪一步失败。
set -euo pipefail

REPO="${REPO:-/var/lib/nanomuse/workspace/coloros-ui-kit}"
BRANCH="${BRANCH:-design-watch}"
SOURCE_REF="${SOURCE_REF:-origin/main}"
WT="$REPO/.design-watch"          # design-watch 分支的工作树
SRC="$REPO/.design-watch-src"     # origin/main 的只读检出，运行工具用

step() { echo "== $*"; }
trap 'echo "失败：第 $LINENO 行（$BASH_COMMAND）"' ERR

cd "$REPO"
step "fetch"
git fetch --quiet --prune origin

step "准备 $SOURCE_REF 检出"
if [ -d "$SRC" ]; then git -C "$SRC" checkout --quiet --detach "$SOURCE_REF"
else git worktree add --quiet --detach "$SRC" "$SOURCE_REF"; fi

step "准备 $BRANCH 分支"
if [ ! -d "$WT" ]; then
  if git ls-remote --exit-code --heads origin "$BRANCH" >/dev/null 2>&1; then
    git worktree add --quiet -B "$BRANCH" "$WT" "origin/$BRANCH"
  else
    git worktree add --quiet --detach "$WT" origin/main
    git -C "$WT" checkout --quiet --orphan "$BRANCH"
    git -C "$WT" rm -rq --cached . && find "$WT" -mindepth 1 -maxdepth 1 ! -name .git -exec rm -rf {} +
  fi
else
  git -C "$WT" checkout --quiet "$BRANCH"
  if git ls-remote --exit-code --heads origin "$BRANCH" >/dev/null 2>&1; then git -C "$WT" reset --quiet --hard "origin/$BRANCH"; fi
fi

step "抓取比对"
DESIGN_WATCH_STATE="$WT/watch-state.json" DESIGN_WATCH_REPORTS="$WT/reports" DESIGN_WATCH_CACHE="$REPO/.design-watch-cache" \
  python3 "$SRC/tools/design_watch.py"

step "提交"
cd "$WT"
git add -A
if git diff --cached --quiet; then echo "没有变化，不提交"; exit 0; fi
git -c user.name="design-watch" -c user.email="design-watch@users.noreply.github.com" \
  commit --quiet -m "design-watch: $(date +%F) 来源比对" -m "由 tools/design_watch_job.sh 生成，只含 watch-state.json 与 reports/。"
step "推送 $BRANCH"
git push --quiet origin "HEAD:refs/heads/$BRANCH"
echo "已推送 $BRANCH：$(git rev-parse --short HEAD)"
