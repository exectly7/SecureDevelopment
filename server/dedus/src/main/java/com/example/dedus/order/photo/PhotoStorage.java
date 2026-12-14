package com.example.dedus.order.photo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;

import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@Component
public class PhotoStorage implements AutoCloseable {
    private final S3Client client;
    private final String bucket;

    public PhotoStorage(@Value("${S3_ENDPOINT:}") String endpoint, @Value("${S3_REGION:us-east-1}") String region,
                        @Value("${S3_BUCKET:}") String bucket, @Value("${S3_ACCESS_KEY:}") String access,
                        @Value("${S3_SECRET_KEY:}") String secret) {
        this.bucket = bucket;
        if (endpoint.isBlank() || bucket.isBlank() || access.isBlank() || secret.isBlank()) {
            client = null;
            return;
        }

        client = S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .forcePathStyle(true)
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(access, secret)))
                .overrideConfiguration(config -> config.apiCallTimeout(Duration.ofSeconds(12)))
                .build();
    }

    public boolean enabled() {
        return client != null;
    }

    private S3Client storage() {
        if (!enabled()) throw new ResponseStatusException(SERVICE_UNAVAILABLE);
        return client;
    }

    private String key(UUID id) {
        return "intake/" + id + ".jpg";
    }

    public void save(UUID id, byte[] image) {
        storage().putObject(r -> r.bucket(bucket).key(key(id)).contentType("image/jpeg"), RequestBody.fromBytes(image));
    }

    public byte[] read(UUID id) {
        return storage().getObjectAsBytes(r -> r.bucket(bucket).key(key(id))).asByteArray();
    }

    public void delete(UUID id) {
        storage().deleteObject(r -> r.bucket(bucket).key(key(id)));
    }

    @Override
    public void close() {
        if (enabled()) client.close();
    }
}
