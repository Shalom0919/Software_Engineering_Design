package cn.freshchef.common;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.api.FileStore;
import cn.freshchef.common.api.ObjectKey;
import cn.freshchef.common.api.UploadSource;
import cn.freshchef.common.domain.Role;
import cn.freshchef.support.WebTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;

/** API-FILE-01：魔数、大小、用途与角色。 */
class FileUploadApiTest extends WebTestBase {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};

    @MockBean
    private FileStore fileStore;

    @BeforeEach
    void stubStore() {
        when(fileStore.put(any())).thenAnswer(inv -> {
            UploadSource s = inv.getArgument(0);
            return new ObjectKey(s.objectKey(), "https://cos.example/" + s.objectKey());
        });
    }

    @Test
    void userUploadsReceiptPng() throws Exception {
        String token = registerUser(uniqueName("up"));
        mvc.perform(multipart("/api/v1/common/files")
                        .file(new MockMultipartFile("file", "a.jpg", "image/jpeg", PNG))
                        .param("purpose", "RECEIPT")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.objectKey").value(org.hamcrest.Matchers.matchesPattern("receipt/\\d+/\\w+\\.png")))
                .andExpect(jsonPath("$.data.size").value(PNG.length))
                .andExpect(jsonPath("$.data.url").isNotEmpty());
    }

    @Test
    void rejectsFakeImageAndBadPurpose() throws Exception {
        String token = registerUser(uniqueName("up"));
        mvc.perform(multipart("/api/v1/common/files")
                        .file(new MockMultipartFile("file", "a.png", "image/png", "not an image".getBytes()))
                        .param("purpose", "RECEIPT")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(11001));
        mvc.perform(multipart("/api/v1/common/files")
                        .file(new MockMultipartFile("file", "a.png", "image/png", PNG))
                        .param("purpose", "AVATAR")
                        .header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(multipart("/api/v1/common/files")
                        .param("purpose", "RECEIPT")
                        .header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.code").value(10001));
    }

    @Test
    void requiresUserOrContentAdmin() throws Exception {
        mvc.perform(multipart("/api/v1/common/files")
                        .file(new MockMultipartFile("file", "a.png", "image/png", PNG))
                        .param("purpose", "RECIPE"))
                .andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/v1/common/files")
                        .file(new MockMultipartFile("file", "a.png", "image/png", PNG))
                        .param("purpose", "RECIPE")
                        .header("Authorization", bearer(adminToken(Role.SYSTEM_ADMIN))))
                .andExpect(status().isForbidden());
        String content = adminToken(Role.CONTENT_ADMIN);
        mvc.perform(multipart("/api/v1/common/files")
                        .file(new MockMultipartFile("file", "a.png", "image/png", PNG))
                        .param("purpose", "RECIPE")
                        .header("Authorization", bearer(content)))
                .andExpect(status().isOk());
        mvc.perform(multipart("/api/v1/common/files")
                        .file(new MockMultipartFile("file", "a.png", "image/png", PNG))
                        .param("purpose", "RECEIPT")
                        .header("Authorization", bearer(content)))
                .andExpect(status().isForbidden());
    }
}
