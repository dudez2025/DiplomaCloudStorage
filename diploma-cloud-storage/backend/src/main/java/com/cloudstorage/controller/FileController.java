package com.cloudstorage.controller;

import com.cloudstorage.model.dto.FileInfoResponse;
import com.cloudstorage.model.dto.RenameRequest;
import com.cloudstorage.service.FileService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @GetMapping("/list")
    public ResponseEntity<List<FileInfoResponse>> listFiles(
            Authentication authentication,
            @RequestParam(defaultValue = "100") int limit) {

        String username = authentication.getName();
        List<FileInfoResponse> files = fileService.listFiles(username, limit);
        return ResponseEntity.ok(files);
    }

    @PostMapping(value = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> uploadFile(
            Authentication authentication,
            @RequestParam("filename") String filename,
            @RequestParam("file") MultipartFile file) {

        String username = authentication.getName();
        fileService.uploadFile(username, filename, file);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/file")
    public void downloadFile(
            Authentication authentication,
            @RequestParam("filename") String filename,
            HttpServletResponse response) {

        String username = authentication.getName();
        fileService.downloadFile(username, filename, response);
    }

    @DeleteMapping("/file")
    public ResponseEntity<Void> deleteFile(
            Authentication authentication,
            @RequestParam("filename") String filename) {

        String username = authentication.getName();
        fileService.deleteFile(username, filename);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/file")
    public ResponseEntity<Void> renameFile(
            Authentication authentication,
            @RequestParam("filename") String oldFilename,
            @Valid @RequestBody RenameRequest renameRequest) {

        String username = authentication.getName();
        fileService.renameFile(username, oldFilename, renameRequest.getName());
        return ResponseEntity.ok().build();
    }
}