package org.fream.plugins.example;

import org.fream.plugin.FreamPlugin;
import org.fream.plugin.LimitDefinition;
import org.fream.plugin.PermissionDefinition;
import org.fream.plugin.PluginDescriptor;
import org.fream.plugin.PluginManifest;
import org.springframework.stereotype.Component;

import java.util.logging.Logger;

/**
 * Entry point of the plugin, the server finds it as the one Spring bean of the jar that implements
 * {@link FreamPlugin}.
 *
 * <h2>Using this module as a template</h2>
 * <ol>
 *     <li>Copy the module folder and change artifactId and name in pom.xml.</li>
 *     <li>Choose an id, 2 to 40 characters from a-z, 0-9 and - and set it in
 *     src/main/resources/fream-plugin.properties and in {@link #ID}.</li>
 *     <li>Move the Java files to the package org.fream.plugins.<id>, with _ instead of
 *     - in the id. The server refuses classes of the plugin in any other package below
 *     org.fream.</li>
 *     <li>Rename the classes, everything else, endpoint paths, setting keys, rights, the data store is derived
 *     from {@link #ID}, so nothing else has to change.</li>
 * </ol>
 *
 * <h2>What this example shows</h2>
 * <ul>
 *     <li>{@link ExampleSettings} declares a setting and checks its values.</li>
 *     <li>{@link ExampleController} offers endpoints, protected by rights and a limit.</li>
 *     <li>{@link ExampleNotes} keeps data per user in the key value store of the plugin.</li>
 *     <li>{@link ExampleWelcomeListener} reacts to an event of the core.</li>
 *     <li>fream-client/ is the client part, pages inside the Fream client.</li>
 *     <li>fream-admin/ is the configuration page in the admin panel.</li>
 * </ul>
 */
@Component
public class ExamplePlugin implements FreamPlugin {

    /**
     * Plugin id, must be the same as id in fream-plugin.properties, a test checks it
     */
    public static final String ID = "example";

    /**
     * Every endpoint of a plugin lives below this path, the server refuses endpoints anywhere else
     */
    public static final String BASE_PATH = "/api/plugins/" + ID;

    /**
     * Rights and limits of a plugin are named plugin.<id>.<name>, admins assign them to roles in the admin
     * panel, every plugin also gets plugin.<id>.use automatically, without it a user cannot reach the plugin
     * at all, the server checks that for every endpoint
     */
    public static final String RIGHT_GREET = "plugin." + ID + ".greet";
    public static final String RIGHT_NOTES = "plugin." + ID + ".notes";
    public static final String RIGHT_STATS = "plugin." + ID + ".stats";
    public static final String LIMIT_NOTES = "plugin." + ID + ".max_notes";

    private static final Logger LOG = Logger.getLogger(ExamplePlugin.class.getName());

    /**
     * What the plugin is and needs. {@link PluginManifest#ofJarOf} reads id, name, version and the requirements
     * from fream-plugin.properties of this jar, so code and manifest can never disagree, the server reads
     * the same file before it loads any class of the plugin
     */
    private final PluginDescriptor descriptor = PluginManifest.ofJarOf(ExamplePlugin.class).toDescriptorBuilder()
            .author("Fream")
            .description("Template for plugins with endpoints, rights and a limit, a validated setting, notes in "
                    + "the key value store, an event listener, a client part and a configuration page.")
            // grantedByDefault true means roles that follow the defaults, the role USER as delivered allow it
            .permissions(
                    new PermissionDefinition(RIGHT_GREET, "Greet", "May read the greeting", true),
                    new PermissionDefinition(RIGHT_NOTES, "Notes", "May keep notes", true),
                    // false means only roles that allow it explicitly, and the admin role, which allows everything
                    new PermissionDefinition(RIGHT_STATS, "Statistics", "May read the usage statistics", false))
            // A number per user that roles can change, here how many notes one user may keep
            .limits(new LimitDefinition(LIMIT_NOTES, "Notes per user", "Largest number of notes of one user", 20, ""))
            // Entry file of the client part, relative to fream-client/ in the jar, false: users may decline it
            .clientBundle("plugin.json", false)
            // Configuration page, relative to fream-admin/ in the jar, shown behind the gear icon in the plugin menu
            .configPage("index.html")
            .build();

    @Override
    public PluginDescriptor descriptor() {
        return descriptor;
    }

    /**
     * Called after the start, plugins this one depends on first and when an admin switches the plugin on, start
     * timers or open connections here, an exception keeps the plugin switched off and is shown in the plugin menu
     */
    @Override
    public void onEnable() {
        LOG.info("Example plugin enabled");
    }

    /**
     * Called when an admin switches the plugin off or a plugin it depends on stops, stop here whatever
     * {@link #onEnable()} started, endpoints and event listeners of the plugin stop working on their own
     */
    @Override
    public void onDisable() {
        LOG.info("Example plugin disabled");
    }
}
