package org.fream.plugins.example;

import org.fream.events.CoreEvents;
import org.fream.events.FreamEventListener;
import org.fream.plugin.LimitDefinition;
import org.springframework.stereotype.Component;

/**
 * Reacts to an event of the core, every new user finds a first note
 * <p>
 * The core delivers its events after the change is committed, on a background thread and only while the plugin
 * runs, events carry ids, not objects, load what you need through the service interfaces of the plugin API, an
 * exception here is logged and never reaches the core. {@link CoreEvents} lists all events
 */
@Component
public class ExampleWelcomeListener implements FreamEventListener<CoreEvents.UserCreated> {

    static final String WELCOME_NOTE = "Welcome! This note was written by the example plugin when your account was created.";

    private final ExampleNotes notes;

    public ExampleWelcomeListener(ExampleNotes notes) {
        this.notes = notes;
    }

    /**
     * Event type
     * @return Class UserCreated
     */
    @Override
    public Class<CoreEvents.UserCreated> eventType() {
        return CoreEvents.UserCreated.class;
    }

    /**
     * Writes a welcome note for a new user
     * @param event: UserCreated core event
     */
    @Override
    public void onEvent(CoreEvents.UserCreated event) {
        notes.add(event.userId(), WELCOME_NOTE, LimitDefinition.UNLIMITED);
    }
}
