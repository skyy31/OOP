package com.backend.demo.service.file;

import com.backend.demo.dto.FileUploadResponse;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface FileUploadService {
    FileUploadResponse storeFile(MultipartFile file) throws IOException;
    Resource loadFileAsResource(String fileName) throws IOException;
}
