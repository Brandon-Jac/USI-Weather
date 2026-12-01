/*
 * UnsubscribeSecretStore.java
 *
 * Generates and stores a persistent secret used
 * to securely sign unsubscribe links.
 * 
 * AI Assistance:
 * OpenAI ChatGPT assisted with keeping the secret 
 * outside the GitHub project.
 */

package edu.usi.backend;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Base64;

public final class UnsubscribeSecretStore {
    private UnsubscribeSecretStore() {
    }

    // Loads the saved secret or creates one if needed
    public static byte[] loadOrCreate(String configuredSecret) {

        // Store the secret outside the GitHub project
        Path secretFile = Path.of(System.getProperty("user.home"),
            ".usi-weather", "unsubscribe-secret.txt");
        try {
            Files.createDirectories(secretFile.getParent());
            String secret;

            if (Files.exists(secretFile)) {
                // Use the previously saved secret
                secret = Files.readString(secretFile, StandardCharsets.UTF_8).trim();

            } else {
                if (configuredSecret != null && !configuredSecret.isBlank()) {
                    // Preserve an existing secret
                    secret = configuredSecret;

                } else {
                    // Generate a new secure random secret
                    byte[] randomBytes = new byte[32];
                    new SecureRandom().nextBytes(randomBytes);

                    secret = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
                }

                try {
                    // Create the file without overwriting an existing one
                    Files.writeString(
                        secretFile,
                        secret,
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE_NEW
                    );

                } catch (FileAlreadyExistsException ex) {

                    // Another startup may have already created it
                    secret = Files.readString(secretFile, StandardCharsets.UTF_8).trim();
                }
            }

            if (secret.length() < 32) {
                throw new IllegalStateException(
                    "Unsubscribe secret must contain at least 32 characters"
                );
            }

            // Prevent accidentally switching signing secrets
            if (configuredSecret != null
                    && !configuredSecret.isBlank()
                    && !configuredSecret.equals(secret)) {

                throw new IllegalStateException(
                    "Configured secret differs from saved secret"
                );
            }

            return secret.getBytes(StandardCharsets.UTF_8);

        } catch (IOException ex) {

            throw new IllegalStateException(
                "Could not load or save unsubscribe secret",
                ex
            );
        }
    }
}
