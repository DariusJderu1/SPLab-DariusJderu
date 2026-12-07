package sp.roadmap.observers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class RoadmapSubject implements Subject
{
    private static final Logger logger = LoggerFactory.getLogger(RoadmapSubject.class);

    private final Set<Observer> observers = new CopyOnWriteArraySet<>();

    @Override
    public void attach(Observer observer)
    {
        observers.add(Objects.requireNonNull(observer));
    }

    @Override
    public void detach(Observer observer)
    {
        observers.remove(observer);
    }

    @Override
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void notifyObservers(RoadmapChangedEvent event)
    {
        for(Observer observer : observers)
        {
            try
            {
                observer.update(event);
            }
            catch(RuntimeException exception)
            {
                logger.warn("Un observator nu a primit notificarea pentru planul {}.", event.roadmapId(), exception);
            }
        }
    }
}
