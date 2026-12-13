package org.fream.plugins.example;

import org.fream.plugin.LimitDefinition;
import org.fream.plugin.data.PluginDataStore;
import org.fream.plugin.data.PluginDataStores;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Notes of each user, kept in the key value store of the plugin
 * <p>
 * The key value store needs no tables of its own and suits small amounts of data, values are text, often JSON the
 * plugin writes itself, it is grouped into collections, here one collection per user with one entry per note, the
 * store is emptied by "delete data" in the plugin menu
 * <p>
 * Larger or relational data belongs into own tables in the schema of the plugin, see the chapter on server
 * plugins in the documentation
 */
@Service
public class ExampleNotes {

    /**
     * Longest note in characters
     */
    public static final int MAX_NOTE_LENGTH = 500;

    private static final String STATS = "stats";
    private static final String NOTES_CREATED = "notes_created";

    /**
     * Result of {@link #add}.
     */
    public enum AddResult { ADDED, EMPTY, TOO_LONG, LIMIT_REACHED }

    private final PluginDataStore store;

    public ExampleNotes(PluginDataStores stores) {
        // Each plugin asks for its own store by its id and only ever sees its own entries
        this.store = stores.forPlugin(ExamplePlugin.ID);
    }

    /**
     * The notes of a user, by note id, oldest first, ids sort by time
     */
    public Map<String, String> list(UUID userId) {
        return store.all(collection(userId));
    }

    /**
     * Adds a note unless the user reached the limit
     *
     * @param maxNotes: long limit of the user, {@link LimitDefinition#UNLIMITED} for no limit
     */
    public AddResult add(UUID userId, String text, long maxNotes) {
        String note = text == null ? "" : text.strip();
        if (note.isEmpty()) {
            return AddResult.EMPTY;
        }
        if (note.length() > MAX_NOTE_LENGTH) {
            return AddResult.TOO_LONG;
        }
        if (maxNotes != LimitDefinition.UNLIMITED && store.keys(collection(userId)).size() >= maxNotes) {
            return AddResult.LIMIT_REACHED;
        }
        store.put(collection(userId), newId(), note);
        countCreated();
        return AddResult.ADDED;
    }

    /**
     * @return false if the user had no note with this id
     */
    public boolean delete(UUID userId, String noteId) {
        return store.delete(collection(userId), noteId);
    }

    /**
     * Notes created since the plugin was installed, or its data was deleted
     */
    public long createdCount() {
        return store.get(STATS, NOTES_CREATED).map(Long::parseLong).orElse(0L);
    }

    /**
     * Helper Method: Counts created notes in the plugin store
     */
    private void countCreated() {
        // Not atomic, two requests at the same moment may count once, good enough for a statistic
        store.put(STATS, NOTES_CREATED, Long.toString(createdCount() + 1));
    }

    /**
     * Helper Method: Store collection of a user
     * @param userId: UUID user id
     * @return String Collection name
     */
    private static String collection(UUID userId) {
        return "notes-" + userId;
    }

    /**
     * Last id handed out, so ids keep growing even for notes created in the same millisecond
     */
    private static final AtomicLong LAST_ID = new AtomicLong();

    /**
     * Time based id with 13 digits, sorts in creation order
     */
    private static String newId() {
        long id = LAST_ID.updateAndGet(last -> Math.max(System.currentTimeMillis(), last + 1));
        return String.format("%013d", id);
    }

    /**
     * Looks up one note, used by tests and handy for own endpoints
     */
    public Optional<String> get(UUID userId, String noteId) {
        return store.get(collection(userId), noteId);
    }
}
