package com.backend.demo.service.file;

import com.backend.demo.dto.FileUploadResponse;
import com.backend.demo.model.UploadFile;
import com.backend.demo.repository.UploadFileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileUploadServiceImpl implements FileUploadService {

    private final UploadFileRepository uploadFileRepository;
    private final Path uploadDirectory = Paths.get("uploads");

    @Override
    public FileUploadResponse storeFile(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File tidak boleh kosong");
        }

        Files.createDirectories(uploadDirectory);

        String originalFileName = StringUtils.cleanPath(file.getOriginalFilename());
        String storedFileName = UUID.randomUUID() + "-" + originalFileName;
        Path targetLocation = uploadDirectory.resolve(storedFileName);

        Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

        UploadFile uploadFile = UploadFile.builder()
                .fileName(storedFileName)
                .originalFileName(originalFileName)
                .contentType(file.getContentType())
                .size(file.getSize())
                .url("/api/v1/files/download/" + storedFileName)
                .uploadedAt(LocalDateTime.now())
                .build();

        uploadFileRepository.save(uploadFile);

        return new FileUploadResponse(
                uploadFile.getOriginalFileName(),
                uploadFile.getUrl(),
                uploadFile.getContentType(),
                uploadFile.getSize()
        );
    }

    @Override
    public Resource loadFileAsResource(String fileName) throws IOException {
        Path filePath = uploadDirectory.resolve(fileName).normalize();
        Resource resource = new UrlResource(filePath.toUri());
        if (resource.exists() && resource.isReadable()) {
            return resource;
        }
        throw new IOException("File not found " + fileName);
    }
}
