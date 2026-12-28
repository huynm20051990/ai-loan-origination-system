# --- SSH Key Pair ---

resource "tls_private_key" "app" {
  algorithm = "RSA"
  rsa_bits  = 4096
}

resource "aws_key_pair" "app" {
  key_name   = "${var.app_name}-key"
  public_key = tls_private_key.app.public_key_openssh
}

# Save private key locally so you can SSH in
resource "local_file" "private_key" {
  content         = tls_private_key.app.private_key_pem
  filename        = "${path.module}/${var.app_name}-key.pem"
  file_permission = "0600"
}

# --- Latest Ubuntu 24.04 AMI ---

data "aws_ami" "ubuntu" {
  most_recent = true
  owners      = ["099720109477"] # Canonical

  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }

  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}

# --- EC2 Instance ---

resource "aws_instance" "app" {
  ami                    = data.aws_ami.ubuntu.id
  instance_type          = var.instance_type
  key_name               = aws_key_pair.app.key_name
  vpc_security_group_ids = [aws_security_group.app.id]

  root_block_device {
    volume_size = 30
    volume_type = "gp3"
  }

  user_data = templatefile("${path.module}/user_data.sh", {
    repo_url                = var.repo_url
    repo_branch             = var.repo_branch
    postgres_db             = var.postgres_db
    postgres_usr            = var.postgres_usr
    postgres_pwd            = var.postgres_pwd
    kc_admin_usr            = var.kc_admin_usr
    kc_admin_pwd            = var.kc_admin_pwd
    kc_keycloak_db          = var.kc_keycloak_db
    kc_keycloak_usr         = var.kc_keycloak_usr
    kc_keycloak_pwd         = var.kc_keycloak_pwd
    gemini_api_key          = var.gemini_api_key
    assessment_sa_client_id = var.assessment_sa_client_id
    assessment_sa_username  = var.assessment_sa_username
    assessment_sa_password  = var.assessment_sa_password
  })

  tags = {
    Name = var.app_name
  }
}

# --- Elastic IP (static — survives reboots) ---

resource "aws_eip" "app" {
  instance = aws_instance.app.id
  domain   = "vpc"

  tags = {
    Name = "${var.app_name}-eip"
  }
}
