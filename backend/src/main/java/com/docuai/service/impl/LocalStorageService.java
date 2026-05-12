package com.docuai.service.impl;

import com.docuai.exception.AppException;
import com.docuai.service.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
@Slf4j
public class LocalStorageService implements StorageService {

    @Value("${storage.local.path:./uploads}")
    private String storagePath;

    @Value("${server.port:8080}")
    private String serverPort;

    @Override
    public String store(MultipartFile file, String userId) {
        try {
            Path userDir = Paths.get(storagePath, userId);
            Files.createDirectories(userDir);

            String extension = "";
            String originalName = file.getOriginalFilename();
            if (originalName != null && originalName.contains(".")) {
                extension = originalName.substring(originalName.lastIndexOf("."));
            }
            String filename = UUID.randomUUID() + extension;
            Path destination = userDir.resolve(filename);

            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            String relativePath = userId + "/" + filename;
            log.info("File stored: {}", relativePath);
            return relativePath;

        } catch (IOException e) {
            log.error("Failed to store file: {}", e.getMessage(), e);
            throw new AppException("Failed to store file: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public String getUrl(String path) {
        return "/api/v1/files/" + path;
    }

    @Override
    public void delete(String path) {
        try {
            Path filePath = Paths.get(storagePath, path);
            Files.deleteIfExists(filePath);
            log.info("File deleted: {}", path);
        } catch (IOException e) {
            log.warn("Failed to delete file {}: {}", path, e.getMessage());
        }
    }

    @Override
    public byte[] load(String path) {
        try {
            Path filePath = Paths.get(storagePath, path);
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new AppException("File not found: " + path, HttpStatus.NOT_FOUND);
        }
    }
}
