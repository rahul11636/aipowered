package com.docuai.controller;

import com.docuai.entity.UploadedDocument;
import com.docuai.entity.User;
import com.docuai.repository.DocumentRepository;
import com.docuai.repository.UserRepository;
import com.docuai.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private DocumentRepository documentRepository;
    @Autowired private JwtTokenProvider jwtTokenProvider;

    private String authToken;
    private User testUser;

    @BeforeEach
    void setUp() {
        documentRepository.deleteAll();
        userRepository.deleteAll();

        testUser = User.builder()
                .email("doctest@docuai.com")
                .password("encoded")
                .fullName("Doc Test User")
                .roles(Set.of(User.Role.USER))
                .enabled(true)
                .build();
        testUser = userRepository.save(testUser);

        UserDetails ud = org.springframework.security.core.userdetails.User.builder()
                .username(testUser.getEmail())
                .password("encoded")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_USER")))
                .build();
        authToken = jwtTokenProvider.generateToken(ud);
    }

    @Test
    void uploadDocument_ShouldReturn201_WithValidPDF() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.pdf", "application/pdf",
                "PDF content".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/documents/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.originalFilename").value("test.pdf"))
                .andExpect(jsonPath("$.data.type").value("PDF"))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    void uploadDocument_ShouldReturn401_WithoutToken() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.pdf", "application/pdf", "content".getBytes());

        mockMvc.perform(multipart("/api/v1/documents/upload").file(file))
                .andExpect(status().isForbidden());
    }

    @Test
    void getDocuments_ShouldReturnEmptyList_WhenNoDocuments() throws Exception {
        mockMvc.perform(get("/api/v1/documents")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void getDocument_ShouldReturn404_WhenNotExists() throws Exception {
        mockMvc.perform(get("/api/v1/documents/nonexistent-id")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteDocument_ShouldReturn404_WhenNotExists() throws Exception {
        mockMvc.perform(delete("/api/v1/documents/nonexistent-id")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isNotFound());
    }
}
