#!/bin/bash
# 每日 03:00（东八区）全库逻辑备份到 /backups，保留最近 7 份。
set -u
while true; do
  now=$(date +%s)
  next=$(date -d "03:00" +%s)
  [ "$next" -le "$now" ] && next=$(date -d "tomorrow 03:00" +%s)
  sleep $((next - now))
  file="/backups/freshchef-$(date +%Y%m%d-%H%M).sql.gz"
  if mysqldump -h mysql -uroot --single-transaction --routines --databases freshchef | gzip > "$file"; then
    echo "$(date '+%F %T') 备份完成 $file"
  else
    echo "$(date '+%F %T') 备份失败" >&2
    rm -f "$file"
  fi
  ls -1t /backups/freshchef-*.sql.gz 2>/dev/null | tail -n +8 | xargs -r rm -f
done
