package com.cloudstorage.service;

import com.cloudstorage.exception.FileStorageException;
import com.cloudstorage.model.FileEntity;
import com.cloudstorage.model.User;
import com.cloudstorage.model.dto.FileInfoResponse;
import com.cloudstorage.repository.FileEntityRepository;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private final FileEntityRepository fileRepository;
    private final UserService userService;

    @Value("${storage.path}")
    private String storagePath;

    public List<FileInfoResponse> listFiles(String username, int limit) {
        User user = userService.getUserByUsername(username);

        return fileRepository.findByUser(user).stream()
                .limit(limit > 0 ? limit : 100)
                .map(this::toFileInfoResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void uploadFile(String username, String filename, MultipartFile file) {
        User user = userService.getUserByUsername(username);

        if (fileRepository.existsByUserAndFilename(user, filename)) {
            throw new FileStorageException("File already exists: " + filename);
        }

        try {
            Path storageDir = Paths.get(storagePath);
            if (!Files.exists(storageDir)) {
                Files.createDirectories(storageDir);
            }

            String uniquePath = generateUniquePath(user.getId(), filename);
            Path targetPath = Paths.get(storagePath, uniquePath);

            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            FileEntity fileEntity = FileEntity.builder()
                    .filename(filename)
                    .size(file.getSize())
                    .storagePath(uniquePath)
                    .user(user)
                    .build();

            fileRepository.save(fileEntity);

            log.info("File uploaded: {} by user: {}", filename, username);

        } catch (IOException e) {
            log.error("Failed to upload file: {}", filename, e);
            throw new FileStorageException("Failed to upload file: " + e.getMessage());
        }
    }

    public void downloadFile(String username, String filename, HttpServletResponse response) {
        User user = userService.getUserByUsername(username);

        FileEntity fileEntity = fileRepository.findByUserAndFilename(user, filename)
                .orElseThrow(() -> new FileStorageException("File not found: " + filename));

        try {
            Path filePath = Paths.get(storagePath, fileEntity.getStoragePath());

            if (!Files.exists(filePath)) {
                throw new FileStorageException("File not found on disk: " + filename);
            }

            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
            response.setContentLengthLong(fileEntity.getSize());

            Files.copy(filePath, response.getOutputStream());
            response.getOutputStream().flush();

            log.info("File downloaded: {} by user: {}", filename, username);

        } catch (IOException e) {
            log.error("Failed to download file: {}", filename, e);
            throw new FileStorageException("Failed to download file: " + e.getMessage());
        }
    }

    @Transactional
    public void deleteFile(String username, String filename) {
        User user = userService.getUserByUsername(username);

        FileEntity fileEntity = fileRepository.findByUserAndFilename(user, filename)
                .orElseThrow(() -> new FileStorageException("File not found: " + filename));

        try {
            Path filePath = Paths.get(storagePath, fileEntity.getStoragePath());
            if (Files.exists(filePath)) {
                Files.delete(filePath);
            }

            fileRepository.delete(fileEntity);

            log.info("File deleted: {} by user: {}", filename, username);

        } catch (IOException e) {
            log.error("Failed to delete file: {}", filename, e);
            throw new FileStorageException("Failed to delete file: " + e.getMessage());
        }
    }

    @Transactional
    public void renameFile(String username, String oldFilename, String newFilename) {
        User user = userService.getUserByUsername(username);

        if (fileRepository.existsByUserAndFilename(user, newFilename)) {
            throw new FileStorageException("File already exists with name: " + newFilename);
        }

        FileEntity fileEntity = fileRepository.findByUserAndFilename(user, oldFilename)
                .orElseThrow(() -> new FileStorageException("File not found: " + oldFilename));

        fileEntity.setFilename(newFilename);
        fileRepository.save(fileEntity);

        log.info("File renamed: {} -> {} by user: {}", oldFilename, newFilename, username);
    }

    private FileInfoResponse toFileInfoResponse(FileEntity fileEntity) {
        return FileInfoResponse.builder()
                .filename(fileEntity.getFilename())
                .size(fileEntity.getSize())
                .updatedAt(fileEntity.getUpdatedAt().toEpochSecond(java.time.ZoneOffset.UTC) * 1000)
                .build();
    }

    private String generateUniquePath(Long userId, String filename) {
        return userId + "/" + System.currentTimeMillis() + "_" + filename;
    }
}