#!/bin/bash
# Chay 1 lan khi volume MySQL duoc tao moi (docker-entrypoint-initdb.d).
# Tao database rieng cho tung service (database-per-service) va cap quyen cho user ung dung
# lay tu bien moi truong MYSQL_USER (khong dung root cho service).
set -euo pipefail

DATABASES="user_auth_db wallet_db transaction_db reporting_db notification_db"

for db in $DATABASES; do
  mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE DATABASE IF NOT EXISTS \`${db}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON \`${db}\`.* TO '${MYSQL_USER}'@'%';
SQL
done

mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" -e "FLUSH PRIVILEGES;"
