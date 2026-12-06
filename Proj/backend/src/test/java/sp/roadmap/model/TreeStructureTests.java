package sp.roadmap.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreeStructureTests
{
    @Test
    void buildsTreeWithModulesAndAllLeafTypes()
    {
        Roadmap roadmap = new Roadmap("Java");
        LearningModule module = new LearningModule("OOP");
        LearningModule submodule = new LearningModule("Mostenire");
        Lesson lesson = new Lesson("Clase", "Clase de baza si derivate", 30);
        Exercise exercise = new Exercise("Exercitiu", "Construieste o ierarhie", 45);
        Resource resource = new Resource("Material", "https://example.com/java");
        Note note = new Note("Observatii", "Reciteste exemplele");

        roadmap.add(module);
        module.add(submodule);
        submodule.add(lesson);
        submodule.add(exercise);
        submodule.add(resource);
        submodule.add(note);

        assertNull(roadmap.getParent());
        assertSame(roadmap, module.getParent());
        assertSame(module, submodule.getParent());
        assertEquals(List.of(lesson, exercise, resource, note), submodule.getChildren());

        for(LearningNode node : submodule.getChildren())
            assertSame(submodule, node.getParent());
    }

    @Test
    void rejectsNullNode()
    {
        LearningModule module = new LearningModule("OOP");

        assertThrows(IllegalArgumentException.class, () -> module.add(null));
        assertTrue(module.getChildren().isEmpty());
    }

    @Test
    void keepsRoadmapAsRoot()
    {
        Roadmap roadmap = new Roadmap("Java");
        Roadmap anotherRoadmap = new Roadmap("Spring");
        LearningModule module = new LearningModule("OOP");

        assertThrows(IllegalArgumentException.class, () -> module.add(roadmap));
        assertThrows(IllegalArgumentException.class, () -> anotherRoadmap.add(roadmap));
        assertNull(roadmap.getParent());
        assertTrue(module.getChildren().isEmpty());
        assertTrue(anotherRoadmap.getChildren().isEmpty());
    }

    @Test
    void rejectsDuplicateChild()
    {
        LearningModule module = new LearningModule("OOP");
        Lesson lesson = new Lesson("Clase", "Introducere", 30);
        module.add(lesson);

        assertThrows(IllegalArgumentException.class, () -> module.add(lesson));
        assertEquals(List.of(lesson), module.getChildren());
        assertSame(module, lesson.getParent());
    }

    @Test
    void rejectsSecondParentWithoutChangingTheTree()
    {
        LearningModule firstModule = new LearningModule("OOP");
        LearningModule secondModule = new LearningModule("Recapitulare");
        Lesson lesson = new Lesson("Clase", "Introducere", 30);
        firstModule.add(lesson);

        assertThrows(IllegalArgumentException.class, () -> secondModule.add(lesson));
        assertEquals(List.of(lesson), firstModule.getChildren());
        assertTrue(secondModule.getChildren().isEmpty());
        assertSame(firstModule, lesson.getParent());
    }

    @Test
    void rejectsModuleAsItsOwnChild()
    {
        LearningModule module = new LearningModule("OOP");

        assertThrows(IllegalArgumentException.class, () -> module.add(module));
        assertTrue(module.getChildren().isEmpty());
        assertNull(module.getParent());
    }

    @Test
    void rejectsCycleThroughSeveralModules()
    {
        LearningModule first = new LearningModule("OOP");
        LearningModule second = new LearningModule("Mostenire");
        LearningModule third = new LearningModule("Exemple");
        first.add(second);
        second.add(third);

        assertThrows(IllegalArgumentException.class, () -> third.add(first));
        assertNull(first.getParent());
        assertSame(first, second.getParent());
        assertSame(second, third.getParent());
        assertTrue(third.getChildren().isEmpty());
    }

    @Test
    void movesDetachedSubtreeAndPreservesItsChildren()
    {
        Roadmap firstRoadmap = new Roadmap("Java");
        Roadmap secondRoadmap = new Roadmap("Recapitulare Java");
        LearningModule module = new LearningModule("OOP");
        Lesson lesson = new Lesson("Clase", "Introducere", 30);
        module.add(lesson);
        firstRoadmap.add(module);

        firstRoadmap.remove(module);

        assertNull(module.getParent());
        assertTrue(firstRoadmap.getChildren().isEmpty());
        assertSame(module, lesson.getParent());

        secondRoadmap.add(module);

        assertSame(secondRoadmap, module.getParent());
        assertEquals(List.of(module), secondRoadmap.getChildren());
        assertEquals(List.of(lesson), module.getChildren());
    }

    @Test
    void removingUnrelatedNodeDoesNotChangeItsParent()
    {
        LearningModule firstModule = new LearningModule("OOP");
        LearningModule secondModule = new LearningModule("Recapitulare");
        Note note = new Note("Observatii", "Reciteste exemplele");
        firstModule.add(note);

        secondModule.remove(note);

        assertSame(firstModule, note.getParent());
        assertEquals(List.of(note), firstModule.getChildren());
        assertTrue(secondModule.getChildren().isEmpty());
    }

    @Test
    void childrenCannotBeChangedThroughTheReturnedList()
    {
        LearningModule module = new LearningModule("OOP");
        Note note = new Note("Observatii", "Reciteste exemplele");
        module.add(note);

        assertThrows(UnsupportedOperationException.class, () -> module.getChildren().clear());
        assertEquals(List.of(note), module.getChildren());
        assertSame(module, note.getParent());
    }
}
