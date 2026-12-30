package sp.roadmap.controllers;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import sp.roadmap.persistence.NodeRepository;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:roadmapControllerTests",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.h2.console.enabled=false"
})
@AutoConfigureMockMvc
class RoadmapsControllerTests
{
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NodeRepository nodesRepository;

    @Test
    void createsAndRetrievesRoadmap() throws Exception
    {
        int roadmapId = createRoadmap();

        mockMvc.perform(get("/api/roadmaps/{id}", roadmapId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(roadmapId))
                .andExpect(jsonPath("$.title").value("Java"))
                .andExpect(jsonPath("$.type").value("ROADMAP"))
                .andExpect(jsonPath("$.children").isEmpty());
    }

    @Test
    void addsModuleAndLessonToRoadmap() throws Exception
    {
        int roadmapId = createRoadmap();
        int moduleId = addModule(roadmapId);
        int lessonId = addLesson(roadmapId, moduleId);

        mockMvc.perform(get("/api/roadmaps/{id}", roadmapId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.children[0].id").value(moduleId))
                .andExpect(jsonPath("$.children[0].type").value("MODULE"))
                .andExpect(jsonPath("$.children[0].children[0].id").value(lessonId))
                .andExpect(jsonPath("$.children[0].children[0].type").value("LESSON"))
                .andExpect(jsonPath("$.children[0].children[0].completed").value(false));
    }

    @Test
    void updatesRoadmapSummaryAfterCompletingLesson() throws Exception
    {
        int roadmapId = createRoadmap();
        int lessonId = addLesson(roadmapId, roadmapId);

        mockMvc.perform(get("/api/roadmaps/{id}/summary", roadmapId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedActivities").value(0))
                .andExpect(jsonPath("$.remainingEstimatedMinutes").value(30))
                .andExpect(jsonPath("$.progressPercentage").value(0.0));

        mockMvc.perform(patch("/api/roadmaps/{id}/nodes/{nodeId}", roadmapId, lessonId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"completed": true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));

        mockMvc.perform(get("/api/roadmaps/{id}/summary", roadmapId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivities").value(1))
                .andExpect(jsonPath("$.completedActivities").value(1))
                .andExpect(jsonPath("$.remainingEstimatedMinutes").value(0))
                .andExpect(jsonPath("$.progressPercentage").value(100.0));
    }

    @Test
    void deletesModuleAndItsChildren() throws Exception
    {
        int roadmapId = createRoadmap();
        int moduleId = addModule(roadmapId);
        int lessonId = addLesson(roadmapId, moduleId);

        mockMvc.perform(delete("/api/roadmaps/{id}/nodes/{nodeId}", roadmapId, moduleId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/roadmaps/{id}", roadmapId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.children").isEmpty());

        assertTrue(nodesRepository.findById(moduleId).isEmpty());
        assertTrue(nodesRepository.findById(lessonId).isEmpty());
    }

    private int createRoadmap() throws Exception
    {
        return create("/api/roadmaps", """
                {"title": "Java"}
                """);
    }

    private int addModule(int roadmapId) throws Exception
    {
        return create("/api/roadmaps/" + roadmapId + "/nodes", """
                {"type": "MODULE", "title": "OOP"}
                """);
    }

    private int addLesson(int roadmapId, int parentId) throws Exception
    {
        return create("/api/roadmaps/" + roadmapId + "/nodes", """
                {
                    "parentId": %d,
                    "type": "LESSON",
                    "title": "Clase",
                    "content": "Clase de baza si derivate",
                    "estimatedDurationMinutes": 30
                }
                """.formatted(parentId));
    }

    private int create(String url, String body) throws Exception
    {
        String response = mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(response, "$.id");
    }
}
