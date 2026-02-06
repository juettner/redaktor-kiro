# Technology Stack

This document defines the preferred technology stack and frameworks for this project.

## Backend

### Language & Framework
- **Language**: Java (latest LTS version)
- **Framework**: Spring Boot (latest stable version)
- **Build Tool**: Maven or Gradle

### Database
- **Primary Database**: PostgreSQL
- **ORM/Data Access**: Spring Data JPA

### Testing
- **Testing Framework**: Spock Framework
- **Testing Language**: Groovy
- **Test Types**: Unit tests, integration tests, and property-based tests using Spock

## Frontend

### Framework
- **Framework**: Next.js (latest stable version)
- **Language**: TypeScript (preferred) or JavaScript
- **Package Manager**: npm or yarn

### Testing
- **E2E Testing**: Cypress
- **Component Testing**: Cypress Component Testing (optional)

## Deployment

### Cloud Provider
- **Provider**: AWS (Amazon Web Services)

### Preferred AWS Services
- **Compute**: AWS Elastic Beanstalk, ECS, or Lambda
- **Database**: Amazon RDS for PostgreSQL
- **Storage**: Amazon S3
- **CDN**: Amazon CloudFront
- **API Gateway**: AWS API Gateway (if using serverless)
- **Container Registry**: Amazon ECR (if using containers)

## Development Practices

- Follow Spring Boot best practices and conventions
- Use dependency injection and inversion of control
- Implement RESTful API design principles
- Write comprehensive tests using Spock for backend
- Use Cypress for automated frontend testing
- Maintain clean separation between frontend and backend
