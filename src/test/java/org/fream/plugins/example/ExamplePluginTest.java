package org.fream.plugins.example;

import org.fream.events.CoreEvents;
import org.fream.plugin.LimitDefinition;
import org.fream.plugin.PluginDescriptor;
import org.fream.plugin.data.PluginDataStore;
import org.fream.plugin.data.PluginDataStores;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that run without a server, the services of the core are replaced by small fakes, here an in memory key
 * value store, keep tests like these when you build on this template: they run with ./mvnw test
 */
class ExamplePluginTest {

    /**
     * In memory stand in for the key value store of the server
     */
    static final class MemoryStores implements PluginDataStores {
        final Map<String, TreeMap<String, String>> data = new TreeMap<>();

        /**
         * In memory store of a plugin
         * @param pluginId: String plugin id
         * @return PluginDataStore Store
         */
        @Override
        public PluginDataStore forPlugin(String pluginId) {
            return new PluginDataStore() {
                TreeMap<String, String> c(String collection) {
                    return data.computeIfAbsent(collection, k -> new TreeMap<>());
                }
                @Override public String pluginId() { return pluginId; }
                @Override public Optional<String> get(String collection, String key) { return Optional.ofNullable(c(collection).get(key)); }
                @Override public void put(String collection, String key, String value) { c(collection).put(key, value); }
                @Override public boolean delete(String collection, String key) { return c(collection).remove(key) != null; }
                @Override public List<String> keys(String collection) { return new ArrayList<>(c(collection).keySet()); }
                @Override public Map<String, String> all(String collection) { return new TreeMap<>(c(collection)); }
                @Override public int deleteCollection(String collection) { int n = c(collection).size(); data.remove(collection); return n; }
            };
        }
    }

    /**
     * Descriptor comes from the manifest and matches the id constant
     */
    @Test
    void descriptorComesFromTheManifestAndMatchesTheIdConstant() {
        PluginDescriptor d = new ExamplePlugin().descriptor();
        assertEquals(ExamplePlugin.ID, d.id(), "fream-plugin.properties and ExamplePlugin.ID must name the same id");
        assertFalse(d.version().contains("@"), "Maven filled in the version: " + d.version());
        assertEquals("plugin.json", d.clientBundle());
        assertEquals("index.html", d.configPage());
    }

    /**
     * Rights limits and settings are namespaced
     */
    @Test
    void rightsLimitsAndSettingsAreNamespaced() {
        PluginDescriptor d = new ExamplePlugin().descriptor();
        String prefix = "plugin." + ExamplePlugin.ID + ".";
        assertTrue(d.permissions().stream().allMatch(p -> p.key().startsWith(prefix)));
        assertTrue(d.limits().stream().allMatch(l -> l.key().startsWith(prefix)));
        assertTrue(new ExampleSettings().getInitialSettings().stream().allMatch(s -> s.key().startsWith(prefix)));
        assertTrue(ExamplePlugin.BASE_PATH.equals("/api/plugins/" + ExamplePlugin.ID));
    }

    /**
     * Greeting is validated
     */
    @Test
    void greetingIsValidated() {
        ExampleSettings s = new ExampleSettings();
        assertTrue(s.supports(ExampleSettings.GREETING));
        assertFalse(s.supports("plugin.other.greeting"));
        assertTrue(s.validate(ExampleSettings.GREETING, "Hi").isEmpty());
        assertTrue(s.validate(ExampleSettings.GREETING, "  ").isPresent());
        assertTrue(s.validate(ExampleSettings.GREETING, null).isPresent());
        assertTrue(s.validate(ExampleSettings.GREETING, "x".repeat(ExampleSettings.MAX_GREETING_LENGTH + 1)).isPresent());
        assertTrue(s.validate(ExampleSettings.GREETING, ExampleSettings.DEFAULT_GREETING).isEmpty(), "the default is valid");
    }

    /**
     * Notes are per user and respect the limit
     */
    @Test
    void notesArePerUserAndRespectTheLimit() {
        ExampleNotes notes = new ExampleNotes(new MemoryStores());
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        assertEquals(ExampleNotes.AddResult.ADDED, notes.add(a, " first ", 2));
        assertEquals(ExampleNotes.AddResult.ADDED, notes.add(a, "second", 2));
        assertEquals(ExampleNotes.AddResult.LIMIT_REACHED, notes.add(a, "third", 2));
        assertEquals(ExampleNotes.AddResult.ADDED, notes.add(a, "third", LimitDefinition.UNLIMITED));
        assertEquals(List.of("first", "second", "third"), new ArrayList<>(notes.list(a).values()), "oldest first, trimmed");
        assertTrue(notes.list(b).isEmpty(), "other users see nothing");
        assertEquals(3, notes.createdCount());
    }

    /**
     * Invalid notes are rejected
     */
    @Test
    void invalidNotesAreRejected() {
        ExampleNotes notes = new ExampleNotes(new MemoryStores());
        UUID a = UUID.randomUUID();
        assertEquals(ExampleNotes.AddResult.EMPTY, notes.add(a, "   ", 5));
        assertEquals(ExampleNotes.AddResult.EMPTY, notes.add(a, null, 5));
        assertEquals(ExampleNotes.AddResult.TOO_LONG, notes.add(a, "x".repeat(ExampleNotes.MAX_NOTE_LENGTH + 1), 5));
        assertEquals(ExampleNotes.AddResult.LIMIT_REACHED, notes.add(a, "x", 0));
        assertEquals(0, notes.createdCount());
    }

    /**
     * Deleting only touches own notes
     */
    @Test
    void deletingOnlyTouchesOwnNotes() {
        ExampleNotes notes = new ExampleNotes(new MemoryStores());
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        notes.add(a, "mine", 5);
        String id = notes.list(a).keySet().iterator().next();
        assertFalse(notes.delete(b, id), "another user cannot delete it");
        assertTrue(notes.get(a, id).isPresent());
        assertTrue(notes.delete(a, id));
        assertFalse(notes.delete(a, id), "already gone");
    }

    /**
     * New users get a welcome note
     */
    @Test
    void newUsersGetAWelcomeNote() {
        ExampleNotes notes = new ExampleNotes(new MemoryStores());
        UUID user = UUID.randomUUID();
        new ExampleWelcomeListener(notes).onEvent(new CoreEvents.UserCreated(user));
        assertEquals(List.of(ExampleWelcomeListener.WELCOME_NOTE), new ArrayList<>(notes.list(user).values()));
    }
}
