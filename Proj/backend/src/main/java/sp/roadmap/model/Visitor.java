package sp.roadmap.model;

public interface Visitor
{
    void visit(Roadmap roadmap);

    void visit(LearningModule module);

    void visit(Lesson lesson);

    void visit(Exercise exercise);

    void visit(Resource resource);

    void visit(Note note);
}
