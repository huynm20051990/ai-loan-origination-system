#!/bin/bash
set -e

# --- Install Docker ---
curl -fsSL https://get.docker.com | sh
usermod -aG docker ubuntu
systemctl enable docker
systemctl start docker

# --- Install Docker Compose plugin ---
apt-get install -y docker-compose-plugin

# --- Install git ---
apt-get install -y git

# --- Install Java 21 (needed to build JARs) ---
apt-get install -y ca-certificates curl
curl -fsSL https://packages.adoptium.net/artifactory/api/gpg/key/public | gpg --dearmor -o /etc/apt/keyrings/adoptium.gpg
echo "deb [signed-by=/etc/apt/keyrings/adoptium.gpg] https://packages.adoptium.net/artifactory/deb $(lsb_release -cs) main" | tee /etc/apt/sources.list.d/adoptium.list
apt-get update -y
apt-get install -y temurin-21-jdk

# --- Clone repo ---
git clone ${repo_url} /app
cd /app
git checkout ${repo_branch}

# --- Build JARs (skip tests for faster build) ---
cd /app
chmod +x gradlew
./gradlew build -x test --no-daemon

# --- Create .env file ---
cat > /app/.env <<EOF
POSTGRES_DB=${postgres_db}
POSTGRES_USR=${postgres_usr}
POSTGRES_PWD=${postgres_pwd}
KC_ADMIN_USR=${kc_admin_usr}
KC_ADMIN_PWD=${kc_admin_pwd}
KC_KEYCLOAK_DB=${kc_keycloak_db}
KC_KEYCLOAK_USR=${kc_keycloak_usr}
KC_KEYCLOAK_PWD=${kc_keycloak_pwd}
GEMINI_API_KEY=${gemini_api_key}
ASSESSMENT_SA_CLIENT_ID=${assessment_sa_client_id}
ASSESSMENT_SA_USERNAME=${assessment_sa_username}
ASSESSMENT_SA_PASSWORD=${assessment_sa_password}
EOF

chmod 600 /app/.env

# --- Start the application ---
cd /app
docker compose --env-file .env up -d --build

# --- Auto-restart on reboot ---
cat > /etc/systemd/system/app.service <<EOF
[Unit]
Description=AI Loan Origination System
Requires=docker.service
After=docker.service

[Service]
WorkingDirectory=/app
ExecStart=/usr/bin/docker compose --env-file .env up
ExecStop=/usr/bin/docker compose --env-file .env down
Restart=always
User=ubuntu

[Install]
WantedBy=multi-user.target
EOF

systemctl daemon-reload
systemctl enable app
