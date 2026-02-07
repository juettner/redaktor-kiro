package com.pdfredaction.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
public class AwsConfig {
    
    @Value("${aws.s3.region}")
    private String region;
    
    @Value("${aws.credentials.access-key:}")
    private String accessKey;
    
    @Value("${aws.credentials.secret-key:}")
    private String secretKey;
    
    @Bean
    public S3Client s3Client() {
        AwsCredentialsProvider credentialsProvider = getCredentialsProvider();
        
        return S3Client.builder()
            .region(Region.of(region))
            .credentialsProvider(credentialsProvider)
            .build();
    }
    
    @Bean
    public S3Presigner s3Presigner() {
        AwsCredentialsProvider credentialsProvider = getCredentialsProvider();
        
        return S3Presigner.builder()
            .region(Region.of(region))
            .credentialsProvider(credentialsProvider)
            .build();
    }
    
    private AwsCredentialsProvider getCredentialsProvider() {
        // Use explicit credentials if provided, otherwise use default provider chain
        if (accessKey != null && !accessKey.isEmpty() && 
            secretKey != null && !secretKey.isEmpty()) {
            return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKey, secretKey)
            );
        } else {
            return DefaultCredentialsProvider.create();
        }
    }
}
