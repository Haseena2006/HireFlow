package com.hireflow.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    record StoredFile(String storedFilename, String originalFilename, String contentType, long sizeBytes, String sha256) { }

    /** Validates (type, size, content signature) and stores the upload under a server generated name. */
    StoredFile store(MultipartFile file);

    Resource load(String storedFilename);

    void delete(String storedFilename);
}
