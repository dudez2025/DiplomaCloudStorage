package com.cloudstorage.integration;

import com.cloudstorage.CloudStorageApplication;
import com.cloudstorage.model.dto.LoginRequest;
import com.cloudstorage.model.dto.LoginResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = CloudStorageApplication.class)
@AutoConfigureMockMvc
@Testcontainers
class FileControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("test_db")
            .withUsername("test_user")
            .withPassword("test_password");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("storage.path", () -> "target/test-uploads");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String authToken;

    @BeforeEach
    void setUp() throws Exception {
        LoginRequest loginRequest = new LoginRequest("test@example.com", "test123");
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        LoginResponse loginResponse = objectMapper.readValue(
                loginResult.getResponse().getContentAsString(),
                LoginResponse.class
        );
        authToken = loginResponse.getAuthToken();
    }

    @Test
    void shouldUploadFileSuccessfully() throws Exception {
        // given
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "Hello World".getBytes()
        );

        // when & then
        mockMvc.perform(MockMvcRequestBuilders.multipart("/file")
                        .file(file)
                        .param("filename", "test.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());
    }

    @Test
    void shouldGetFilesList() throws Exception {
        // given
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test2.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "Hello World".getBytes()
        );

        mockMvc.perform(MockMvcRequestBuilders.multipart("/file")
                        .file(file)
                        .param("filename", "test2.txt")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        // when & then
        mockMvc.perform(get("/list")
                        .param("limit", "10")
                        .header("auth-token", authToken))
                .andExpect(status().isOk());
    }

    @Test
    void shouldDownloadFileSuccessfully() throws Exception {
        // given
        String filename = "download_test.txt";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                filename,
                MediaType.TEXT_PLAIN_VALUE,
                "Download content".getBytes()
        );

        mockMvc.perform(MockMvcRequestBuilders.multipart("/file")
                        .file(file)
                        .param("filename", filename)
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        // when & then
        mockMvc.perform(get("/file")
                        .param("filename", filename)
                        .header("auth-token", authToken))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRenameFileSuccessfully() throws Exception {
        // given
        String oldFilename = "rename_old.txt";
        String newFilename = "rename_new.txt";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                oldFilename,
                MediaType.TEXT_PLAIN_VALUE,
                "Rename content".getBytes()
        );

        mockMvc.perform(MockMvcRequestBuilders.multipart("/file")
                        .file(file)
                        .param("filename", oldFilename)
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        String renameRequest = "{\"name\":\"" + newFilename + "\"}";

        // when & then
        mockMvc.perform(put("/file")
                        .param("filename", oldFilename)
                        .header("auth-token", authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(renameRequest))
                .andExpect(status().isOk());
    }

    @Test
    void shouldDeleteFileSuccessfully() throws Exception {
        // given
        String filename = "delete_test.txt";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                filename,
                MediaType.TEXT_PLAIN_VALUE,
                "Delete content".getBytes()
        );

        mockMvc.perform(MockMvcRequestBuilders.multipart("/file")
                        .file(file)
                        .param("filename", filename)
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        // when & then
        mockMvc.perform(delete("/file")
                        .param("filename", filename)
                        .header("auth-token", authToken))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturnUnauthorizedWhenNoToken() throws Exception {
        // when & then
        mockMvc.perform(get("/list"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnBadRequestWhenUploadDuplicateFile() throws Exception {
        // given
        String filename = "duplicate.txt";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                filename,
                MediaType.TEXT_PLAIN_VALUE,
                "Content".getBytes()
        );

        mockMvc.perform(MockMvcRequestBuilders.multipart("/file")
                        .file(file)
                        .param("filename", filename)
                        .header("auth-token", authToken))
                .andExpect(status().isOk());

        // when & then
        mockMvc.perform(MockMvcRequestBuilders.multipart("/file")
                        .file(file)
                        .param("filename", filename)
                        .header("auth-token", authToken))
                .andExpect(status().isBadRequest());
    }
}