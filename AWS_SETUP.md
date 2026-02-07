# AWS Infrastructure Setup Guide

This document provides instructions for setting up the required AWS infrastructure for the PDF Redaction Tool.

## Prerequisites

- AWS Account with appropriate permissions
- AWS CLI installed and configured
- Terraform or AWS Console access

## Required AWS Services

### 1. Amazon S3 Bucket

Create an S3 bucket for storing PDF files:

```bash
# Using AWS CLI
aws s3 mb s3://pdf-redaction-bucket --region us-east-1

# Enable versioning
aws s3api put-bucket-versioning \
  --bucket pdf-redaction-bucket \
  --versioning-configuration Status=Enabled

# Enable server-side encryption
aws s3api put-bucket-encryption \
  --bucket pdf-redaction-bucket \
  --server-side-encryption-configuration '{
    "Rules": [{
      "ApplyServerSideEncryptionByDefault": {
        "SSEAlgorithm": "AES256"
      }
    }]
  }'
```

**CORS Configuration:**

Create a file `cors.json`:

```json
{
  "CORSRules": [
    {
      "AllowedHeaders": ["*"],
      "AllowedMethods": ["GET", "PUT", "POST"],
      "AllowedOrigins": ["http://localhost:3000", "https://your-domain.com"],
      "ExposeHeaders": []
    }
  ]
}
```

Apply CORS configuration:

```bash
aws s3api put-bucket-cors \
  --bucket pdf-redaction-bucket \
  --cors-configuration file://cors.json
```

### 2. Amazon RDS PostgreSQL

Create a PostgreSQL database instance:

```bash
# Using AWS CLI
aws rds create-db-instance \
  --db-instance-identifier pdf-redaction-db \
  --db-instance-class db.t3.micro \
  --engine postgres \
  --engine-version 16.1 \
  --master-username postgres \
  --master-user-password YOUR_SECURE_PASSWORD \
  --allocated-storage 20 \
  --storage-encrypted \
  --vpc-security-group-ids sg-xxxxxxxx \
  --db-subnet-group-name your-subnet-group \
  --backup-retention-period 7 \
  --preferred-backup-window "03:00-04:00" \
  --preferred-maintenance-window "mon:04:00-mon:05:00"
```

**Database Configuration:**

1. Note the endpoint URL after creation
2. Update security group to allow inbound traffic on port 5432
3. Create the database:

```sql
CREATE DATABASE pdf_redaction;
```

### 3. IAM Role and Policies

Create an IAM role for the application with S3 access:

**Policy Document (s3-access-policy.json):**

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": [
        "s3:PutObject",
        "s3:GetObject",
        "s3:DeleteObject",
        "s3:ListBucket"
      ],
      "Resource": [
        "arn:aws:s3:::pdf-redaction-bucket",
        "arn:aws:s3:::pdf-redaction-bucket/*"
      ]
    }
  ]
}
```

Create the policy and role:

```bash
# Create policy
aws iam create-policy \
  --policy-name PdfRedactionS3Access \
  --policy-document file://s3-access-policy.json

# Create role (for EC2/ECS)
aws iam create-role \
  --role-name PdfRedactionAppRole \
  --assume-role-policy-document '{
    "Version": "2012-10-17",
    "Statement": [{
      "Effect": "Allow",
      "Principal": {"Service": "ec2.amazonaws.com"},
      "Action": "sts:AssumeRole"
    }]
  }'

# Attach policy to role
aws iam attach-role-policy \
  --role-name PdfRedactionAppRole \
  --policy-arn arn:aws:iam::YOUR_ACCOUNT_ID:policy/PdfRedactionS3Access
```

### 4. VPC and Security Groups

**Security Group for Application:**

```bash
# Create security group
aws ec2 create-security-group \
  --group-name pdf-redaction-app-sg \
  --description "Security group for PDF Redaction application" \
  --vpc-id vpc-xxxxxxxx

# Allow HTTP/HTTPS
aws ec2 authorize-security-group-ingress \
  --group-id sg-xxxxxxxx \
  --protocol tcp \
  --port 80 \
  --cidr 0.0.0.0/0

aws ec2 authorize-security-group-ingress \
  --group-id sg-xxxxxxxx \
  --protocol tcp \
  --port 443 \
  --cidr 0.0.0.0/0
```

**Security Group for RDS:**

```bash
# Create security group
aws ec2 create-security-group \
  --group-name pdf-redaction-db-sg \
  --description "Security group for PDF Redaction database" \
  --vpc-id vpc-xxxxxxxx

# Allow PostgreSQL from application security group
aws ec2 authorize-security-group-ingress \
  --group-id sg-yyyyyyyy \
  --protocol tcp \
  --port 5432 \
  --source-group sg-xxxxxxxx
```

## Environment Configuration

After setting up AWS resources, update your environment files:

**Backend (.env):**

```bash
DATABASE_URL=jdbc:postgresql://your-rds-endpoint:5432/pdf_redaction
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=your_secure_password
AWS_S3_BUCKET_NAME=pdf-redaction-bucket
AWS_REGION=us-east-1
```

## Deployment Options

### Option 1: AWS Elastic Beanstalk

1. Create application:
```bash
eb init -p java-21 pdf-redaction-tool --region us-east-1
```

2. Create environment:
```bash
eb create pdf-redaction-env
```

3. Deploy:
```bash
eb deploy
```

### Option 2: Amazon ECS with Fargate

1. Create ECR repository
2. Build and push Docker image
3. Create ECS cluster
4. Create task definition
5. Create service

### Option 3: EC2 Instance

1. Launch EC2 instance with Java 21
2. Attach IAM role
3. Install application
4. Configure as systemd service

## Cost Estimation

**Monthly costs (approximate):**

- S3 Storage (100GB): $2.30
- RDS db.t3.micro: $15-20
- Data Transfer: Variable
- EC2/ECS: $10-50 depending on instance type

**Total estimated monthly cost: $30-75**

## Security Checklist

- [ ] S3 bucket has server-side encryption enabled
- [ ] S3 bucket is not publicly accessible
- [ ] RDS instance is in private subnet
- [ ] RDS has encryption at rest enabled
- [ ] Security groups follow principle of least privilege
- [ ] IAM roles use minimal required permissions
- [ ] Database credentials stored in AWS Secrets Manager
- [ ] SSL/TLS enabled for all connections
- [ ] Regular backups configured for RDS
- [ ] CloudWatch logging enabled

## Monitoring

Set up CloudWatch alarms for:

- RDS CPU utilization
- RDS storage space
- S3 bucket size
- Application error rates
- API latency

## Backup and Recovery

- RDS automated backups: 7 days retention
- S3 versioning enabled
- Regular testing of restore procedures

## Next Steps

1. Complete AWS resource setup
2. Update application configuration
3. Run database migrations
4. Deploy application
5. Test end-to-end functionality
6. Set up monitoring and alerts
