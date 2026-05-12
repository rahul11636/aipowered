package com.docuai.service;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {
    String store(MultipartFile file, String userId);
    String getUrl(String path);
    void delete(String path);
    byte[] load(String path);
}
