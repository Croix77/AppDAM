package cl.duoc.m.mpaz;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static cl.duoc.m.mpaz.TestAccounts.SOL;
import static cl.duoc.m.mpaz.TestAccounts.TEACHER;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PhotoControllerTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void teacherCanUploadAndListAnAssignedStudentPhoto() throws Exception {
        mvc.perform(multipart("/api/photos")
                        .file(jpeg())
                        .header(AUTHORIZATION, TEACHER)
                        .param("studentId", "3"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(3))
                .andExpect(jsonPath("$.fileName").value(endsWith(".jpg")));

        mvc.perform(get("/api/photos").header(AUTHORIZATION, TEACHER).param("studentId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(3));
    }

    @Test
    void refusesStudentUploadsAndNonImages() throws Exception {
        mvc.perform(multipart("/api/photos")
                        .file(jpeg())
                        .header(AUTHORIZATION, SOL)
                        .param("studentId", "3"))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/api/photos")
                        .file(jpeg())
                        .header(AUTHORIZATION, TEACHER)
                        .param("studentId", "2"))
                .andExpect(status().isNotFound());

        MockMultipartFile wrongContent = new MockMultipartFile("file", "prueba.jpg", "image/jpeg", new byte[]{1, 2, 3});
        mvc.perform(multipart("/api/photos")
                        .file(wrongContent)
                        .header(AUTHORIZATION, TEACHER)
                        .param("studentId", "3"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private static MockMultipartFile jpeg() throws Exception {
        ByteArrayOutputStream image = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "jpg", image);
        return new MockMultipartFile("file", "avatar.jpg", "image/jpeg", image.toByteArray());
    }
}
