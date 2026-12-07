package sp.roadmap.observers;

@FunctionalInterface
public interface Observer
{
    void update(RoadmapChangedEvent event);
}
