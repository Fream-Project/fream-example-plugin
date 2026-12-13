package org.fream.plugins.example;

import org.fream.settings.SettingCategory;
import org.fream.settings.SettingDefinition;
import org.fream.settings.SettingValidator;
import org.fream.settings.SettingsContributor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Settings of the plugin, changed by admins behind the gear icon in the plugin menu, or on the configuration page,
 * see fream-admin/index.html
 * <p>
 * {@link SettingsContributor} declares them, the server creates each one with its default value on start and keeps the
 * value an admin set, keys start with plugin.<id>.. {@link SettingValidator} checks a new value before it is saved, a
 * rejected value is not saved, and the admin sees the returned reason
 */
@Component
public class ExampleSettings implements SettingsContributor, SettingValidator {

    public static final String GREETING = "plugin." + ExamplePlugin.ID + ".greeting";
    public static final String DEFAULT_GREETING = "Hello from the example plugin";
    static final int MAX_GREETING_LENGTH = 200;

    @Override
    public List<SettingDefinition> getInitialSettings() {
        // Display name, key, category, default value. PLUGINS groups the settings of all plugins in the admin panel
        return List.of(new SettingDefinition("Example plugin: greeting", GREETING, SettingCategory.PLUGINS, DEFAULT_GREETING));
    }

    /**
     * Key belongs to this plugin
     * @param key: String setting key
     * @return boolean true if known
     */
    @Override
    public boolean supports(String key) {
        return GREETING.equals(key);
    }

    /**
     * Checks a setting value
     * @param key: String setting key
     * @param value: String new value
     * @return Optional Error text, empty if valid
     */
    @Override
    public Optional<String> validate(String key, String value) {
        if (value == null || value.isBlank()) {
            return Optional.of("The greeting must not be empty");
        }
        if (value.length() > MAX_GREETING_LENGTH) {
            return Optional.of("The greeting may have at most " + MAX_GREETING_LENGTH + " characters");
        }
        return Optional.empty();
    }
}
