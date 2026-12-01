package com.parqueadero.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;

@Configuration
public class FirebaseConfig {

    @Bean
    public Firestore firestore(
            @Value("${firebase.project-id}") String projectId,
            @Value("${firebase.credentials-path}") String credentialsPath) throws IOException {

        GoogleCredentials credentials = GoogleCredentials.fromStream(
                new FileInputStream(credentialsPath));

        FirestoreOptions options = FirestoreOptions.newBuilder()
                .setProjectId(projectId)
                .setCredentials(credentials)
                .build();

        return options.getService();
    }
}
