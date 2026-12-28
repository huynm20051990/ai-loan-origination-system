output "public_ip" {
  description = "Elastic IP of the EC2 instance"
  value       = aws_eip.app.public_ip
}

output "ssh_command" {
  description = "SSH command to connect to the server"
  value       = "ssh -i ${var.app_name}-key.pem ubuntu@${aws_eip.app.public_ip}"
}

output "ui_url" {
  description = "URL to access the Angular UI"
  value       = "http://${aws_eip.app.public_ip}:4200"
}

output "keycloak_url" {
  description = "URL to access Keycloak"
  value       = "http://${aws_eip.app.public_ip}:8080"
}

output "api_gateway_url" {
  description = "URL to access the API Gateway"
  value       = "http://${aws_eip.app.public_ip}:8081"
}
