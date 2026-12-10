#!/bin/bash
# 应用使用的受限账号（U11）：业务表可增删改查；audit_log 只授予 SELECT 和 INSERT，应用改不了审计。
# MySQL 不能在库级授权后单独收回某张表的权限，所以逐表授权。
ROOT=(mysql -uroot -p"${MYSQL_ROOT_PASSWORD}")
"${ROOT[@]}" -e "CREATE USER IF NOT EXISTS 'freshchef_app'@'%' IDENTIFIED BY '${APP_DB_PASSWORD}';"
for t in $("${ROOT[@]}" -N -e "SELECT table_name FROM information_schema.tables WHERE table_schema = 'freshchef'"); do
  if [ "$t" = "audit_log" ]; then
    "${ROOT[@]}" -e "GRANT SELECT, INSERT ON \`freshchef\`.\`audit_log\` TO 'freshchef_app'@'%';"
  else
    "${ROOT[@]}" -e "GRANT SELECT, INSERT, UPDATE, DELETE ON \`freshchef\`.\`$t\` TO 'freshchef_app'@'%';"
  fi
done
"${ROOT[@]}" -e "FLUSH PRIVILEGES;"
