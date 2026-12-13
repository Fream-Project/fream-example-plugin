package org.fream.plugins.example;

import org.fream.plugin.CurrentUserAccess;
import org.fream.plugin.PermissionCheck;
import org.fream.plugin.PluginMessenger;
import org.fream.plugin.RequiresPermission;
import org.fream.settings.SettingsServiceInterface;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/**
 * Endpoints of the plugin, all below {@link ExamplePlugin#BASE_PATH}.
 * <p>
 * The server answers them only while the plugin is switched on, every request needs a login and the right
 * plugin.<id>.use. {@link RequiresPermission} adds further rights, without login the answer is 401, without
 * a right it is 403 with the name of the missing right
 * <p>
 * Services of the core are injected through their interfaces from the plugin API, never through classes of the
 * server, the client part calls these endpoints with fream.api('/hello'), which adds the login of the user
 */
@RestController
public class ExampleController {

    private final SettingsServiceInterface settings;
    private final PluginMessenger messenger;
    private final CurrentUserAccess currentUser;
    private final PermissionCheck permissions;
    private final ExampleNotes notes;

    public ExampleController(SettingsServiceInterface settings, PluginMessenger messenger, CurrentUserAccess currentUser,
                             PermissionCheck permissions, ExampleNotes notes) {
        this.settings = settings;
        this.messenger = messenger;
        this.currentUser = currentUser;
        this.permissions = permissions;
        this.notes = notes;
    }

    /**
     * The greeting an admin set, setting {@link ExampleSettings#GREETING}, needs the right greet
     */
    @GetMapping(ExamplePlugin.BASE_PATH + "/hello")
    @RequiresPermission(ExamplePlugin.RIGHT_GREET)
    public Map<String, String> hello() {
        return Map.of("greeting", settings.getSettingValueByKeyOr(ExampleSettings.GREETING, ExampleSettings.DEFAULT_GREETING));
    }

    /**
     * Sends a message to all clients of the calling user, the background page of the client part receives it and
     * shows it as a toast, the client sees the type as plugin.<id>.ping
     */
    @PostMapping(ExamplePlugin.BASE_PATH + "/ping")
    public ResponseEntity<?> ping() {
        UUID user = currentUser.currentUserId().orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        messenger.send(ExamplePlugin.ID, user, "ping", "{\"text\":\"Pong from the example plugin\"}");
        return ResponseEntity.ok(Map.of("sent", true));
    }

    /**
     * The notes of the calling user and the limit that applies to them, needs the right notes
     */
    @GetMapping(ExamplePlugin.BASE_PATH + "/notes")
    @RequiresPermission(ExamplePlugin.RIGHT_NOTES)
    public ResponseEntity<?> listNotes() {
        UUID user = currentUser.currentUserId().orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        // limit() returns the value of the roles of the user, or LimitDefinition.UNLIMITED, -1
        return ResponseEntity.ok(Map.of("notes", notes.list(user), "limit", permissions.limit(user, ExamplePlugin.LIMIT_NOTES)));
    }

    /**
     * Adds a note, the client part sends {@code {"text": ""}}, which Spring turns into the map, answers 409 when
     * the limit of the user is reached and 400 for an empty or too long text
     */
    @PostMapping(ExamplePlugin.BASE_PATH + "/notes")
    @RequiresPermission(ExamplePlugin.RIGHT_NOTES)
    public ResponseEntity<?> addNote(@RequestBody Map<String, String> body) {
        UUID user = currentUser.currentUserId().orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        long limit = permissions.limit(user, ExamplePlugin.LIMIT_NOTES);
        return switch (notes.add(user, body.get("text"), limit)) {
            case ADDED -> ResponseEntity.ok(Map.of("added", true));
            case EMPTY -> ResponseEntity.badRequest().body(Map.of("error", "EMPTY"));
            case TOO_LONG -> ResponseEntity.badRequest().body(Map.of("error", "TOO_LONG", "max", ExampleNotes.MAX_NOTE_LENGTH));
            case LIMIT_REACHED -> ResponseEntity.status(409).body(Map.of("error", "LIMIT_REACHED", "limit", limit));
        };
    }

    /**
     * Deletes one note of the calling user
     */
    @DeleteMapping(ExamplePlugin.BASE_PATH + "/notes/{id}")
    @RequiresPermission(ExamplePlugin.RIGHT_NOTES)
    public ResponseEntity<?> deleteNote(@PathVariable String id) {
        UUID user = currentUser.currentUserId().orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        return notes.delete(user, id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    /**
     * Usage statistics for the configuration page in the admin panel, the right stats is not granted by default,
     * so only the admin role and roles that allow it explicitly get an answer
     */
    @GetMapping(ExamplePlugin.BASE_PATH + "/stats")
    @RequiresPermission(ExamplePlugin.RIGHT_STATS)
    public Map<String, Object> stats() {
        return Map.of("notesCreated", notes.createdCount());
    }
}
