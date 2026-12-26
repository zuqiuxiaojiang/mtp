#!/usr/bin/env bash
# 把关键错误提炼到 Actions Summary，并过滤 Gradle 守护进程噪音
set -u
LOG="/tmp/build.log"
SUMMARY="${GITHUB_STEP_SUMMARY:-/dev/stderr}"
{
  echo "## 构建诊断"
  echo
  if [ ! -f "$LOG" ]; then
    echo "_未找到日志，请到“运行详情”查看原始输出。_"
    exit 0
  fi
  HITS=$(grep -nE "^(e: |.*: error:|.*FAILED|.*Execution failed for task|.*Could not (resolve|find|get)|.*找不到|.*无法解析|.*Compilation failed|Caused by:)" "$LOG" \
         | grep -vE "org\.gradle\.(internal|launcher|api)|DaemonCommandExecution|BuildOperation" | head -40)
  if [ -z "$HITS" ]; then
    echo "_未识别到典型错误行，原始日志尾部：_"
    echo; echo '```'; tail -40 "$LOG"; echo '```'
  else
    echo "**关键错误行（前 40 条）**"; echo; echo '```'; echo "$HITS"; echo '```'
  fi
  echo; echo "**产物**"; echo
  ls -Rlh app/build/outputs 2>/dev/null | head -40 || echo "_未生成 mtp 包_"
} >> "$SUMMARY"
grep -vE "RequestStopIfSingleUsedDaemon|Daemon will be stopped|Deprecated Gradle|has been deprecated" "$LOG" || true
