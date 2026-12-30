#!/usr/bin/env bash
# Seed properties against the EC2 production stack.
# EC2 public IP sourced from infra/ec2/terraform.tfstate (Elastic IP).
set -euo pipefail

exec "$(dirname "$0")/seed-properties.sh" \
  "http://16.178.187.176:8081" \
  "http://16.178.187.176:8080"
