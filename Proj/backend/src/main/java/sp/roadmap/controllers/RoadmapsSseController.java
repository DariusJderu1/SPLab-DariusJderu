package sp.roadmap.controllers;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import sp.roadmap.observers.SseObserver;
import sp.roadmap.observers.Subject;

@RestController
public class RoadmapsSseController
{
    private final Subject subject;
    private final TaskScheduler scheduler;

    public RoadmapsSseController(Subject subject, TaskScheduler scheduler)
    {
        this.subject = subject;
        this.scheduler = scheduler;
    }

    @GetMapping(path = "/api/roadmaps/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> subscribe()
    {
        SseEmitter emitter = new SseEmitter(0L);
        SseObserver observer = new SseObserver(subject, emitter);
        observer.subscribe(scheduler);

        return ResponseEntity.ok().cacheControl(CacheControl.noCache()).body(emitter);
    }
}
