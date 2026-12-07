package sp.roadmap.observers;

import org.springframework.http.MediaType;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ScheduledFuture;

public class SseObserver implements Observer
{
    private static final Duration HEARTBEAT_INTERVAL = Duration.ofSeconds(15);

    private final Subject subject;
    private final SseEmitter emitter;
    private ScheduledFuture<?> heartbeat;

    public SseObserver(Subject subject, SseEmitter emitter)
    {
        this.subject = subject;
        this.emitter = emitter;
    }

    public void subscribe(TaskScheduler scheduler)
    {
        // Comentariile SSE ajuta serverul sa detecteze clientii deconectati in repaus.
        heartbeat = scheduler.scheduleWithFixedDelay(
                () -> send(SseEmitter.event().comment("keep-alive")),
                scheduler.getClock().instant().plus(HEARTBEAT_INTERVAL), HEARTBEAT_INTERVAL);

        emitter.onCompletion(this::detach);
        emitter.onError(exception -> detach());
        emitter.onTimeout(() ->
        {
            detach();
            emitter.complete();
        });

        subject.attach(this);
        send(SseEmitter.event().comment("connected"));
    }

    @Override
    public void update(RoadmapChangedEvent event)
    {
        send(SseEmitter.event().name("roadmap-changed").data(event, MediaType.APPLICATION_JSON));
    }

    private void send(SseEmitter.SseEventBuilder event)
    {
        try
        {
            emitter.send(event);
        }
        catch(IOException | IllegalStateException exception)
        {
            detach();
        }
    }

    private void detach()
    {
        subject.detach(this);
        heartbeat.cancel(false);
    }
}
