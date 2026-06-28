package com.cloudstorage.unit;

import com.cloudstorage.exception.FileStorageException;
import com.cloudstorage.model.FileEntity;
import com.cloudstorage.model.User;
import com.cloudstorage.model.dto.FileInfoResponse;
import com.cloudstorage.repository.FileEntityRepository;
import com.cloudstorage.service.FileService;
import com.cloudstorage.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    @Mock
    private FileEntityRepository fileRepository;

    @Mock
    private UserService userService;

    @Mock
    private HttpServletResponse response;

    @InjectMocks
    private FileService fileService;

    private User testUser;
    private FileEntity testFile;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("test@example.com")
                .password("encoded")
                .isActive(true)
                .build();

        testFile = FileEntity.builder()
                .id(1L)
                .filename("test.txt")
                .size(1024L)
                .storagePath("1/123_test.txt")
                .user(testUser)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        ReflectionTestUtils.setField(fileService, "storagePath", "target/test-uploads");
    }

    @Test
    void shouldListFiles() {
        // given
        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.findByUser(testUser)).thenReturn(List.of(testFile));

        // when
        List<FileInfoResponse> files = fileService.listFiles("test@example.com", 10);

        // then
        assertNotNull(files);
        assertEquals(1, files.size());
        assertEquals("test.txt", files.get(0).getFilename());
        assertEquals(1024L, files.get(0).getSize());
    }

    @Test
    void shouldThrowExceptionWhenFileNotFoundForList() {
        // given
        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.findByUser(testUser)).thenReturn(List.of());

        // when
        List<FileInfoResponse> files = fileService.listFiles("test@example.com", 10);

        // then
        assertNotNull(files);
        assertTrue(files.isEmpty());
    }

    @Test
    void shouldUploadFileSuccessfully() throws IOException {
        // given
        String filename = "upload.txt";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                filename,
                "text/plain",
                "Test content".getBytes()
        );

        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.existsByUserAndFilename(testUser, filename)).thenReturn(false);
        when(fileRepository.save(any(FileEntity.class))).thenReturn(testFile);

        // when
        fileService.uploadFile("test@example.com", filename, file);

        // then
        verify(fileRepository).save(any(FileEntity.class));
        Path uploadPath = Paths.get("target/test-uploads");
        // Clean up
        Files.walk(uploadPath)
                .filter(Files::isRegularFile)
                .forEach(p -> {
                    try {
                        Files.delete(p);
                    } catch (IOException e) {
                        // ignore
                    }
                });
    }

    @Test
    void shouldThrowExceptionWhenUploadExistingFile() {
        // given
        String filename = "existing.txt";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                filename,
                "text/plain",
                "Content".getBytes()
        );

        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.existsByUserAndFilename(testUser, filename)).thenReturn(true);

        // when & then
        assertThrows(FileStorageException.class,
                () -> fileService.uploadFile("test@example.com", filename, file));

        verify(fileRepository, never()).save(any(FileEntity.class));
    }

    @Test
    void shouldDeleteFileSuccessfully() throws IOException {
        // given
        String filename = "delete.txt";

        // Создаем файл для удаления
        Path storageDir = Paths.get("target/test-uploads/1");
        Files.createDirectories(storageDir);
        Path testFile = storageDir.resolve("123_delete.txt");
        Files.write(testFile, "Test content".getBytes());

        FileEntity fileEntity = FileEntity.builder()
                .id(1L)
                .filename(filename)
                .size(1024L)
                .storagePath("1/123_delete.txt")
                .user(testUser)
                .build();

        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.findByUserAndFilename(testUser, filename)).thenReturn(Optional.of(fileEntity));

        // when
        fileService.deleteFile("test@example.com", filename);

        // then
        verify(fileRepository).delete(fileEntity);
        assertFalse(Files.exists(testFile));
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonExistentFile() {
        // given
        String filename = "nonexistent.txt";

        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.findByUserAndFilename(testUser, filename)).thenReturn(Optional.empty());

        // when & then
        assertThrows(FileStorageException.class,
                () -> fileService.deleteFile("test@example.com", filename));

        verify(fileRepository, never()).delete(any(FileEntity.class));
    }

    @Test
    void shouldRenameFileSuccessfully() {
        // given
        String oldFilename = "old.txt";
        String newFilename = "new.txt";

        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.existsByUserAndFilename(testUser, newFilename)).thenReturn(false);
        when(fileRepository.findByUserAndFilename(testUser, oldFilename))
                .thenReturn(Optional.of(testFile));

        // when
        fileService.renameFile("test@example.com", oldFilename, newFilename);

        // then
        assertEquals(newFilename, testFile.getFilename());
        verify(fileRepository).save(testFile);
    }

    @Test
    void shouldThrowExceptionWhenRenamingToExistingName() {
        // given
        String oldFilename = "old.txt";
        String newFilename = "exists.txt";

        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.existsByUserAndFilename(testUser, newFilename)).thenReturn(true);

        // when & then
        assertThrows(FileStorageException.class,
                () -> fileService.renameFile("test@example.com", oldFilename, newFilename));

        verify(fileRepository, never()).save(any(FileEntity.class));
    }

    @Test
    void shouldThrowExceptionWhenRenamingNonExistentFile() {
        // given
        String oldFilename = "nonexistent.txt";
        String newFilename = "new.txt";

        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.existsByUserAndFilename(testUser, newFilename)).thenReturn(false);
        when(fileRepository.findByUserAndFilename(testUser, oldFilename))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(FileStorageException.class,
                () -> fileService.renameFile("test@example.com", oldFilename, newFilename));

        verify(fileRepository, never()).save(any(FileEntity.class));
    }

    @Test
    void shouldDownloadFileSuccessfully() throws IOException {
        // given
        String filename = "download.txt";

        // Создаем файл для скачивания
        Path storageDir = Paths.get("target/test-uploads/1");
        Files.createDirectories(storageDir);
        Path filePath = storageDir.resolve("123_download.txt");
        byte[] content = "Download content".getBytes();
        Files.write(filePath, content);

        FileEntity fileEntity = FileEntity.builder()
                .id(1L)
                .filename(filename)
                .size((long) content.length)
                .storagePath("1/123_download.txt")
                .user(testUser)
                .build();

        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.findByUserAndFilename(testUser, filename))
                .thenReturn(Optional.of(fileEntity));

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        when(response.getOutputStream()).thenReturn(new jakarta.servlet.ServletOutputStream() {
            @Override
            public void write(int b) throws IOException {
                baos.write(b);
            }
            @Override
            public boolean isReady() { return true; }
            @Override
            public void setWriteListener(jakarta.servlet.WriteListener listener) {}
        });

        // when
        fileService.downloadFile("test@example.com", filename, response);

        // then
        verify(response).setContentType("application/octet-stream");
        verify(response).setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        assertArrayEquals(content, baos.toByteArray());

        // cleanup
        Files.delete(filePath);
    }

    @Test
    void shouldThrowExceptionWhenDownloadingNonExistentFile() {
        // given
        String filename = "nonexistent.txt";

        when(userService.getUserByUsername("test@example.com")).thenReturn(testUser);
        when(fileRepository.findByUserAndFilename(testUser, filename))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(FileStorageException.class,
                () -> fileService.downloadFile("test@example.com", filename, response));

        verify(response, never()).setContentType(any());
        verify(response, never()).setHeader(any(), any());
    }
}