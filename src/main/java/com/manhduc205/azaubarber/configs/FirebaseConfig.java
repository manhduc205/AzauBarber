package com.manhduc205.azaubarber.configs;

import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.firebase.*;
import com.google.firebase.messaging.FirebaseMessaging;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.*;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.io.IOException;
import java.nio.file.*;
import java.util.stream.Stream;

@Slf4j
@Configuration
@EnableAsync
@EnableConfigurationProperties(FirebaseConfig.Web.class)
public class FirebaseConfig {
    @ConfigurationProperties("firebase.web")
    public record Web(String apiKey, String projectId, String appId, String messagingSenderId, String vapidKey) {
        public boolean valid() {
            return Stream.of(apiKey, projectId, appId, messagingSenderId, vapidKey)
                    .allMatch(s -> s != null && !s.isBlank());
        }
    }

    @Bean(destroyMethod = "delete")
    @ConditionalOnProperty(name = "firebase.enabled", havingValue = "true")
    FirebaseApp firebaseApp(Web web, @Value("${firebase.credentials}") String path) throws IOException {
        if (!web.valid()) throw new IllegalStateException("Thiếu cấu hình Firebase Web hoặc VAPID public key");
        try (var file = Files.newInputStream(Path.of(path))) {
            var credentials = ServiceAccountCredentials.fromStream(file);
            if (!web.projectId().equals(credentials.getProjectId())) {
                throw new IllegalStateException("Firebase Web và service account không cùng project");
            }
            return FirebaseApp.initializeApp(FirebaseOptions.builder()
                    .setCredentials(credentials).setProjectId(web.projectId())
                    .setConnectTimeout(5000).setReadTimeout(10000).build(), "azau-admin");
        }
    }

    @Bean
    @ConditionalOnProperty(name = "firebase.enabled", havingValue = "true")
    FirebaseMessaging messaging(FirebaseApp app) {
        return FirebaseMessaging.getInstance(app);
    }

    @Bean
    ThreadPoolTaskExecutor pushExecutor() {
        var executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("booking-push-");
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setRejectedExecutionHandler((task, pool) -> log.warn("Hàng đợi gửi FCM đã đầy"));
        return executor;
    }
}
