package sp.roadmap.statistics;

import org.junit.jupiter.api.Test;
import sp.roadmap.model.Exercise;
import sp.roadmap.model.LearningModule;
import sp.roadmap.model.Lesson;
import sp.roadmap.model.Note;
import sp.roadmap.model.Resource;
import sp.roadmap.model.Roadmap;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LearningStatisticsTests
{
    @Test
    void returnsZeroStatisticsAndProgressForEmptyRoadmap()
    {
        Roadmap roadmap = new Roadmap("Java");

        LearningStatistics statistics = LearningStatisticsVisitor.calculate(roadmap);

        assertEquals(new LearningStatistics(0, 0, 0, 0), statistics);
        assertEquals(0.0, new ActivityCountProgressStrategy().calculatePercentage(statistics));
        assertEquals(0.0, new EstimatedDurationProgressStrategy().calculatePercentage(statistics));
    }

    @Test
    void countsActivitiesInModulesAndSubmodules()
    {
        Roadmap roadmap = new Roadmap("Java");
        LearningModule module = new LearningModule("OOP");
        LearningModule submodule = new LearningModule("Mostenire");
        Lesson lesson = new Lesson("Clase", "Clase de baza si derivate", 30);
        Exercise exercise = new Exercise("Exercitiu", "Construieste o ierarhie", 45);

        roadmap.add(module);
        module.add(lesson);
        module.add(submodule);
        submodule.add(exercise);
        lesson.setCompleted(true);

        LearningStatistics statistics = LearningStatisticsVisitor.calculate(roadmap);

        assertEquals(2, statistics.totalActivities());
        assertEquals(1, statistics.completedActivities());
        assertEquals(75, statistics.totalEstimatedMinutes());
        assertEquals(45, statistics.remainingEstimatedMinutes());
    }

    @Test
    void ignoresResourcesAndNotesWhenCalculatingStatistics()
    {
        Roadmap roadmap = new Roadmap("Java");
        roadmap.add(new Lesson("Clase", "Clase de baza si derivate", 30));
        roadmap.add(new Resource("Material", "https://example.com/java"));
        roadmap.add(new Note("Observatii", "Reciteste exemplele"));

        LearningStatistics statistics = LearningStatisticsVisitor.calculate(roadmap);

        assertEquals(new LearningStatistics(1, 0, 30, 30), statistics);
    }

    @Test
    void calculatesProgressByActivityCount()
    {
        LearningStatistics statistics = new LearningStatistics(2, 1, 100, 90);
        ProgressStrategy strategy = new ActivityCountProgressStrategy();

        assertEquals(50.0, strategy.calculatePercentage(statistics));
    }

    @Test
    void calculatesProgressByEstimatedDuration()
    {
        LearningStatistics statistics = new LearningStatistics(2, 1, 100, 90);
        ProgressStrategy strategy = new EstimatedDurationProgressStrategy();

        assertEquals(10.0, strategy.calculatePercentage(statistics));
    }
}
