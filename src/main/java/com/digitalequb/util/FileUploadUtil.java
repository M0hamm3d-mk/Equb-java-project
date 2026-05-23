package com.digitalequb.util;

import com.digitalequb.config.AppConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class FileUploadUtil {

    public enum UploadCategory {
        NATIONAL_ID("uploads/national_ids"),
        PAYMENT_PROOF("uploads/payment_proofs"),
        GROUP_REQUEST("uploads/group_requests");

        private final String folder;

        UploadCategory(String folder) {
            this.folder = folder;
        }

        public String folder() {
            return folder;
        }
    }

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "pdf");

    private FileUploadUtil() {}

    public static String save(Path sourceFile, UploadCategory category, long ownerUserId) throws IOException {
        validateSourceFile(sourceFile);

        String extension = getExtension(sourceFile.getFileName().toString());
        String storedName = "user_" + ownerUserId + "_" + System.currentTimeMillis()
                + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + extension;

        Path targetDir = Paths.get(category.folder());
        Files.createDirectories(targetDir);

        Path targetFile = targetDir.resolve(storedName);
        Files.copy(sourceFile, targetFile, StandardCopyOption.REPLACE_EXISTING);

        return category.folder() + "/" + storedName;
    }

    public static void validateSourceFile(Path sourceFile) throws IOException {
        if (sourceFile == null || !Files.isRegularFile(sourceFile)) {
            throw new IOException("Please select a valid file.");
        }

        long maxBytes = AppConfig.getMaxUploadBytes();
        long size = Files.size(sourceFile);
        if (size <= 0) {
            throw new IOException("File is empty.");
        }
        if (size > maxBytes) {
            throw new IOException("File exceeds maximum size of " + (maxBytes / (1024 * 1024)) + " MB.");
        }

        String extension = getExtension(sourceFile.getFileName().toString());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IOException("Allowed file types: JPG, JPEG, PNG, PDF.");
        }
    }

    public static Path resolveStoredPath(String relativePath) {
        return Paths.get(relativePath).toAbsolutePath().normalize();
    }

    private static String getExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            throw new IllegalArgumentException("File must have an extension.");
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
