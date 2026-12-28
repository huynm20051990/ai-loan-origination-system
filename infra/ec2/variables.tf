variable "aws_region" {
  description = "AWS region to deploy into"
  default     = "ap-southeast-1"
}

variable "instance_type" {
  description = "EC2 instance type"
  default     = "m7i-flex.large"
}

variable "app_name" {
  description = "Application name used for resource naming"
  default     = "ai-loan-origination-system"
}

variable "repo_url" {
  description = "Git repository URL to clone on the server"
  default     = "https://github.com/huynm20051990/ai-loan-origination-system.git"
}

variable "repo_branch" {
  description = "Git branch to deploy"
  default     = "main"
}

# --- Secrets (pass via -var or terraform.tfvars, never commit) ---

variable "postgres_db" {
  description = "PostgreSQL database name"
  sensitive   = true
}

variable "postgres_usr" {
  description = "PostgreSQL username"
  sensitive   = true
}

variable "postgres_pwd" {
  description = "PostgreSQL password"
  sensitive   = true
}

variable "kc_admin_usr" {
  description = "Keycloak admin username"
  sensitive   = true
}

variable "kc_admin_pwd" {
  description = "Keycloak admin password"
  sensitive   = true
}

variable "kc_keycloak_db" {
  description = "Keycloak PostgreSQL database name"
  sensitive   = true
}

variable "kc_keycloak_usr" {
  description = "Keycloak PostgreSQL username"
  sensitive   = true
}

variable "kc_keycloak_pwd" {
  description = "Keycloak PostgreSQL password"
  sensitive   = true
}

variable "gemini_api_key" {
  description = "Google Gemini API key"
  sensitive   = true
}

variable "assessment_sa_client_id" {
  description = "Assessment service Keycloak client ID"
  sensitive   = true
}

variable "assessment_sa_username" {
  description = "Assessment service account username"
  sensitive   = true
}

variable "assessment_sa_password" {
  description = "Assessment service account password"
  sensitive   = true
}
