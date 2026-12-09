package za.co.kgosix.learn.config;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
@ConditionalOnProperty(name="worktrail.storage.enabled", havingValue="true")
public class R2StorageConfiguration {
    @Bean(destroyMethod="close")
    S3Client workTrailS3Client(
            @Value("${worktrail.storage.endpoint}") String endpoint,
            @Value("${worktrail.storage.access-key}") String accessKey,
            @Value("${worktrail.storage.secret-key}") String secretKey,
            @Value("${worktrail.storage.bucket}") String bucket
    ) {
        validate(endpoint, accessKey, secretKey, bucket);
        return S3Client.builder().endpointOverride(URI.create(endpoint))
                .region(Region.of("auto"))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey,secretKey)))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build()).build();
    }
    @Bean(destroyMethod="close")
    S3Presigner workTrailS3Presigner(
            @Value("${worktrail.storage.endpoint}") String endpoint,
            @Value("${worktrail.storage.access-key}") String accessKey,
            @Value("${worktrail.storage.secret-key}") String secretKey,
            @Value("${worktrail.storage.bucket}") String bucket
    ) {
        validate(endpoint, accessKey, secretKey, bucket);
        return S3Presigner.builder().endpointOverride(URI.create(endpoint))
                .region(Region.of("auto"))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey,secretKey)))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build()).build();
    }
    private void validate(String endpoint, String accessKey, String secretKey, String bucket) {
        if (endpoint == null || !endpoint.startsWith("https://") || accessKey == null || accessKey.isBlank() || secretKey == null || secretKey.isBlank() || bucket == null || bucket.isBlank()) {
            throw new IllegalStateException("R2 storage is enabled but its HTTPS endpoint, bucket or credentials are missing");
        }
    }
}
