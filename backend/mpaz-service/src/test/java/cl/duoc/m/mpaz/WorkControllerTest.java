package cl.duoc.m.mpaz;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WorkControllerTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void healthIsAvailable() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void listsWorks() throws Exception {
        mvc.perform(get("/api/works"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void createsUpdatesAndDeletesWork() throws Exception {
        String due = LocalDate.now().plusDays(5).toString();
        String body = """
                {
                  "teacherId": 2,
                  "course": "2° Básico A",
                  "subject": "Lenguaje",
                  "title": "Trabajo de prueba",
                  "instructions": "Lee y responde.",
                  "dueDate": "%s",
                  "etiqueta": "test"
                }
                """.formatted(due);

        MvcResult created = mvc.perform(post("/api/works")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Trabajo de prueba"))
                .andExpect(jsonPath("$.etiqueta").value("test"))
                .andReturn();

        Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        String updated = body.replace("Trabajo de prueba", "Trabajo actualizado");
        mvc.perform(put("/api/works/{id}", id.longValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updated))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Trabajo actualizado"));

        mvc.perform(delete("/api/works/{id}", id.longValue()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/works/{id}", id.longValue()))
                .andExpect(status().isNotFound());
    }
}
