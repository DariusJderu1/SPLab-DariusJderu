package sp.roadmap.persistence;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import sp.roadmap.model.Exercise;
import sp.roadmap.model.LearningModule;
import sp.roadmap.model.LearningNode;
import sp.roadmap.model.Lesson;
import sp.roadmap.model.Note;
import sp.roadmap.model.Resource;
import sp.roadmap.model.Roadmap;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.datasource.url=jdbc:h2:mem:roadmapPersistenceTests",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.h2.console.enabled=false"
})
@Transactional
class RoadmapPersistenceTests
{
    @Autowired
    private CrudRepository<Roadmap, Integer> roadmapsRepository;

    @Autowired
    private CrudRepository<LearningNode, Integer> nodesRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAndReloadsNestedTreeWithAllNodeTypes()
    {
        Roadmap roadmap = new Roadmap("Java");
        LearningModule module = new LearningModule("OOP");
        LearningModule submodule = new LearningModule("Mostenire");
        String longText = "Text de studiu. ".repeat(100);
        Lesson lesson = new Lesson("Lectie", longText, 30);
        lesson.setCompleted(true);
        submodule.add(lesson);
        submodule.add(new Exercise("Exercitiu", longText, 45));
        submodule.add(new Resource("Resursa", "https://example.com/java"));
        submodule.add(new Note("Notita", longText));
        module.add(submodule);
        roadmap.add(module);

        Integer id = roadmapsRepository.save(roadmap).getId();
        flushAndClear();

        Roadmap savedRoadmap = roadmapsRepository.findById(id).orElseThrow();
        LearningModule savedModule = (LearningModule) savedRoadmap.get(0);
        LearningModule savedSubmodule = (LearningModule) savedModule.get(0);
        assertEquals("Java", savedRoadmap.getTitle());
        assertNull(savedRoadmap.getParent());
        assertEquals("OOP", savedModule.getTitle());
        assertEquals("Mostenire", savedSubmodule.getTitle());
        assertEquals(id, savedModule.getParent().getId());
        assertEquals(savedModule.getId(), savedSubmodule.getParent().getId());
        assertEquals(List.of("Lectie", "Exercitiu", "Resursa", "Notita"),
                savedSubmodule.getChildren().stream().map(LearningNode::getTitle).toList());

        Lesson savedLesson = (Lesson) savedSubmodule.get(0);
        Exercise savedExercise = (Exercise) savedSubmodule.get(1);
        assertEquals(longText, savedLesson.getContent());
        assertEquals(30, savedLesson.getEstimatedDurationMinutes());
        assertTrue(savedLesson.isCompleted());
        assertEquals(longText, savedExercise.getInstructions());
        assertEquals(45, savedExercise.getEstimatedDurationMinutes());
        assertFalse(savedExercise.isCompleted());
        assertEquals("https://example.com/java", ((Resource) savedSubmodule.get(2)).getUrl());
        assertEquals(longText, ((Note) savedSubmodule.get(3)).getText());

        for(LearningNode node : savedSubmodule.getChildren())
        {
            assertNotNull(node.getId());
            assertEquals(savedSubmodule.getId(), node.getParent().getId());
        }

        assertEquals(1, roadmapsRepository.findAll().size());
        assertEquals(7, nodesRepository.findAll().size());
    }

    @Test
    void mergesChangesAndNewChildrenIntoAnExistingTree()
    {
        Roadmap roadmap = new Roadmap("Java");
        LearningModule module = new LearningModule("OOP");
        Lesson lesson = new Lesson("Clase", "Introducere", 30);
        module.add(lesson);
        roadmap.add(module);
        Integer id = roadmapsRepository.save(roadmap).getId();
        flushAndClear();

        roadmap.setTitle("Java actualizat");
        lesson.setCompleted(true);
        module.add(new Exercise("Exercitiu", "Construieste o clasa", 20));
        roadmapsRepository.save(roadmap);
        flushAndClear();

        Roadmap savedRoadmap = roadmapsRepository.findById(id).orElseThrow();
        LearningModule savedModule = (LearningModule) savedRoadmap.get(0);
        assertEquals("Java actualizat", savedRoadmap.getTitle());
        assertEquals(module.getId(), savedModule.getId());
        assertEquals(lesson.getId(), savedModule.get(0).getId());
        assertTrue(((Lesson) savedModule.get(0)).isCompleted());
        assertEquals(2, savedModule.getChildren().size());
        assertNotNull(savedModule.get(1).getId());
        assertEquals(savedModule.getId(), savedModule.get(1).getParent().getId());
        assertEquals("Construieste o clasa", ((Exercise) savedModule.get(1)).getInstructions());
        assertEquals(4, nodesRepository.findAll().size());
    }

    @Test
    void updatesDetachedActivityThroughNodeRepository()
    {
        Roadmap roadmap = new Roadmap("Java");
        Lesson lesson = new Lesson("Clase", "Introducere", 30);
        roadmap.add(lesson);
        roadmapsRepository.save(roadmap);
        flushAndClear();

        Lesson loadedLesson = (Lesson) nodesRepository.findById(lesson.getId()).orElseThrow();
        entityManager.clear();
        loadedLesson.setTitle("Clase si obiecte");
        loadedLesson.setContent("Continut actualizat");
        loadedLesson.setEstimatedDurationMinutes(40);
        loadedLesson.setCompleted(true);
        nodesRepository.save(loadedLesson);
        flushAndClear();

        Lesson savedLesson = (Lesson) nodesRepository.findById(lesson.getId()).orElseThrow();
        assertEquals("Clase si obiecte", savedLesson.getTitle());
        assertEquals("Continut actualizat", savedLesson.getContent());
        assertEquals(40, savedLesson.getEstimatedDurationMinutes());
        assertTrue(savedLesson.isCompleted());
        assertEquals(roadmap.getId(), savedLesson.getParent().getId());
    }

    @Test
    void deletesMiddleChildAndPreservesRemainingOrder()
    {
        Roadmap roadmap = new Roadmap("Java");
        Note first = new Note("Prima", "Text");
        Note middle = new Note("A doua", "Text");
        Note last = new Note("A treia", "Text");
        roadmap.add(first);
        roadmap.add(middle);
        roadmap.add(last);
        Integer id = roadmapsRepository.save(roadmap).getId();
        flushAndClear();

        nodesRepository.delete(middle);
        flushAndClear();

        Roadmap savedRoadmap = roadmapsRepository.findById(id).orElseThrow();
        assertTrue(nodesRepository.findById(middle.getId()).isEmpty());
        assertEquals(List.of(first.getId(), last.getId()),
                savedRoadmap.getChildren().stream().map(LearningNode::getId).toList());
        assertEquals(id, savedRoadmap.get(0).getParent().getId());
        assertEquals(id, savedRoadmap.get(1).getParent().getId());
        assertEquals(3, nodesRepository.findAll().size());
    }

    @Test
    void deletesSubtreeWithoutDeletingItsParentOrSibling()
    {
        Roadmap roadmap = new Roadmap("Java");
        LearningModule module = new LearningModule("OOP");
        LearningModule submodule = new LearningModule("Mostenire");
        Lesson lesson = new Lesson("Clase", "Introducere", 30);
        Note sibling = new Note("Observatii", "Text");
        submodule.add(lesson);
        module.add(submodule);
        roadmap.add(module);
        roadmap.add(sibling);
        Integer id = roadmapsRepository.save(roadmap).getId();
        flushAndClear();

        nodesRepository.delete(module);
        flushAndClear();

        assertTrue(nodesRepository.findById(module.getId()).isEmpty());
        assertTrue(nodesRepository.findById(submodule.getId()).isEmpty());
        assertTrue(nodesRepository.findById(lesson.getId()).isEmpty());
        Roadmap savedRoadmap = roadmapsRepository.findById(id).orElseThrow();
        assertEquals(1, savedRoadmap.getChildren().size());
        assertEquals(sibling.getId(), savedRoadmap.get(0).getId());
        assertEquals(2, nodesRepository.findAll().size());
    }

    @Test
    void deletesEntireRoadmapWithoutAffectingAnotherRoadmap()
    {
        Roadmap roadmap = new Roadmap("Java");
        LearningModule module = new LearningModule("OOP");
        module.add(new Lesson("Clase", "Introducere", 30));
        roadmap.add(module);
        roadmapsRepository.save(roadmap);

        Roadmap otherRoadmap = new Roadmap("Spring");
        Note note = new Note("Observatii", "Text");
        otherRoadmap.add(note);
        roadmapsRepository.save(otherRoadmap);
        flushAndClear();

        roadmapsRepository.delete(roadmap);
        flushAndClear();

        assertTrue(roadmapsRepository.findById(roadmap.getId()).isEmpty());
        assertEquals(List.of(otherRoadmap.getId()),
                roadmapsRepository.findAll().stream().map(Roadmap::getId).toList());
        assertEquals(Set.of(otherRoadmap.getId(), note.getId()),
                nodesRepository.findAll().stream().map(LearningNode::getId).collect(Collectors.toSet()));
        assertEquals(note.getId(), roadmapsRepository.findById(otherRoadmap.getId()).orElseThrow().get(0).getId());
    }

    @Test
    void movesPersistedSubtreeBetweenRoadmaps()
    {
        Roadmap source = new Roadmap("Java");
        Roadmap destination = new Roadmap("Recapitulare");
        LearningModule module = new LearningModule("OOP");
        Lesson lesson = new Lesson("Clase", "Introducere", 30);
        module.add(lesson);
        source.add(module);
        roadmapsRepository.save(source);
        roadmapsRepository.save(destination);
        flushAndClear();

        Roadmap loadedSource = roadmapsRepository.findById(source.getId()).orElseThrow();
        Roadmap loadedDestination = roadmapsRepository.findById(destination.getId()).orElseThrow();
        LearningModule loadedModule = (LearningModule) loadedSource.get(0);
        loadedSource.remove(loadedModule);
        loadedDestination.add(loadedModule);
        flushAndClear();

        assertTrue(roadmapsRepository.findById(source.getId()).orElseThrow().getChildren().isEmpty());
        Roadmap savedDestination = roadmapsRepository.findById(destination.getId()).orElseThrow();
        assertEquals(1, savedDestination.getChildren().size());
        LearningModule savedModule = (LearningModule) savedDestination.get(0);
        assertEquals(module.getId(), savedModule.getId());
        assertEquals(destination.getId(), savedModule.getParent().getId());
        assertEquals(lesson.getId(), savedModule.get(0).getId());
        assertEquals(module.getId(), savedModule.get(0).getParent().getId());
        assertEquals(4, nodesRepository.findAll().size());
    }

    private void flushAndClear()
    {
        // Fortam scrierea in H2 si reincarcarea obiectelor la urmatoarea citire.
        entityManager.flush();
        entityManager.clear();
    }
}
