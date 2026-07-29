package com.example.arsu.config;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class AppStartupValidator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AppStartupValidator.class);

    private final VideoProperties videoProperties;
    private final FfmpegProperties ffmpegProperties;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private RedisConnectionFactory redisConnectionFactory;

    @Autowired
    private ConnectionFactory rabbitConnectionFactory;

    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String kafkaBootstrapServers;

    public AppStartupValidator(VideoProperties videoProperties, FfmpegProperties ffmpegProperties) {
        this.videoProperties = videoProperties;
        this.ffmpegProperties = ffmpegProperties;
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("Starting ARSU Application Startup Validations...");

        // 1. Validate storage path
        validateStoragePath();

        // 2. Validate FFmpeg presence
        validateFFmpeg();

        // 3. Validate MongoDB Connection
        validateMongoDB();

        // 4. Validate Redis Connection
        validateRedis();

        // 5. Validate RabbitMQ Connection
        validateRabbitMQ();

        // 6. Validate Kafka Connection
        validateKafka();

        log.info("All ARSU Startup Validations PASSED successfully!");
    }

    private void validateStoragePath() {
        log.info("Validating storage path...");
        String rawPath = videoProperties.getStoragePath();
        if (rawPath == null || rawPath.trim().isEmpty()) {
            throw new IllegalStateException("Storage path configuration (video.storage-path) is empty!");
        }

        Path basePath = Paths.get(rawPath);
        Path rawDir = basePath.resolve("raw");
        Path hlsDir = basePath.resolve("hls");

        try {
            // Create directories if they do not exist
            if (!Files.exists(basePath)) {
                Files.createDirectories(basePath);
                log.info("Created base storage directory at: {}", basePath.toAbsolutePath());
            }
            if (!Files.exists(rawDir)) {
                Files.createDirectories(rawDir);
                log.info("Created raw storage directory at: {}", rawDir.toAbsolutePath());
            }
            if (!Files.exists(hlsDir)) {
                Files.createDirectories(hlsDir);
                log.info("Created hls storage directory at: {}", hlsDir.toAbsolutePath());
            }

            // Verify write access by writing a temporary file
            Path testFile = basePath.resolve(".write-test");
            Files.writeString(testFile, "test");
            Files.delete(testFile);
            log.info("Storage path write check: PASSED");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to configure or write to storage directory: " + basePath.toAbsolutePath(), e);
        }
    }

    private void validateFFmpeg() {
        log.info("Validating FFmpeg installation...");
        String ffmpegPath = ffmpegProperties.getPath();
        ProcessBuilder pb = new ProcessBuilder(ffmpegPath, "-version");
        try {
            Process process = pb.start();
            int exitCode = process.waitFor();
            if (exitCode == 0) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String firstLine = reader.readLine();
                    log.info("FFmpeg verification: PASSED. Version info: {}", firstLine);
                }
            } else {
                throw new IllegalStateException("FFmpeg exited with non-zero exit code: " + exitCode);
            }
        } catch (Exception e) {
            throw new IllegalStateException("FFmpeg check FAILED! Please verify that FFmpeg is installed and configured at '" + ffmpegPath + "'.", e);
        }
    }

    private void validateMongoDB() {
        log.info("Validating MongoDB connection...");
        try {
            mongoTemplate.executeCommand("{ping: 1}");
            log.info("MongoDB connection: PASSED");
        } catch (Exception e) {
            throw new IllegalStateException("MongoDB connection FAILED! Check connection string or service health.", e);
        }
    }

    private void validateRedis() {
        log.info("Validating Redis connection...");
        try {
            redisConnectionFactory.getConnection().ping();
            log.info("Redis connection: PASSED");
        } catch (Exception e) {
            throw new IllegalStateException("Redis connection FAILED! Check host/port properties.", e);
        }
    }

    private void validateRabbitMQ() {
        log.info("Validating RabbitMQ connection...");
        try {
            rabbitConnectionFactory.createConnection().close();
            log.info("RabbitMQ connection: PASSED");
        } catch (Exception e) {
            throw new IllegalStateException("RabbitMQ connection FAILED! Check host/port/credentials properties.", e);
        }
    }

    private void validateKafka() {
        log.info("Validating Kafka bootstrap server reachability...");
        Map<String, Object> configs = new HashMap<>();
        configs.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaBootstrapServers);
        configs.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 8000); // 8 seconds request timeout
        configs.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 8000);

        int maxRetries = 10;
        Exception lastException = null;

        for (int i = 1; i <= maxRetries; i++) {
            long startTime = System.currentTimeMillis();
            try (AdminClient adminClient = AdminClient.create(configs)) {
                adminClient.listTopics().names().get(8, TimeUnit.SECONDS);
                log.info("Kafka connection: PASSED (attempt {}) in {} ms", i, (System.currentTimeMillis() - startTime));
                return;
            } catch (Exception e) {
                lastException = e;
                log.warn("Kafka connection attempt {}/{} failed in {} ms: {}", i, maxRetries, (System.currentTimeMillis() - startTime), e.getMessage());
                if (i < maxRetries) {
                    try {
                        Thread.sleep(2000); // 2 seconds delay between retries
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("Kafka validation interrupted", ie);
                    }
                }
            }
        }
        throw new IllegalStateException("Kafka bootstrap server is unreachable after " + maxRetries + " attempts: " + kafkaBootstrapServers, lastException);
    }
}
