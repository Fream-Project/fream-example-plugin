# Example plugin

Template for a plugin with server code and a client part. Every file is commented. The documentation explains the
concepts in the chapter "Plugins" (repository fream-doc, pages "The example plugins" and "Server plugins").

## Contents

| File | Shows |
|---|---|
| `fream-plugin.properties` | Manifest with id, version and requirements |
| `ExamplePlugin.java` | Descriptor with rights, a limit, the client part and the configuration page |
| `ExampleSettings.java` | A setting for admins and the check of its values |
| `ExampleController.java` | Endpoints with rights, a limit and a message to the clients of a user |
| `ExampleNotes.java` | Data per user in the key value store of the plugin |
| `ExampleWelcomeListener.java` | Reaction to an event of the core |
| `fream-client/` | Pages inside the Fream client (level sandbox) |
| `fream-admin/index.html` | Configuration page in the admin panel |
| `ExamplePluginTest.java` | Tests without a server, with an in memory key value store |

## Use as a template

1. Copy or fork this repository. `fream.version` in `pom.xml` is the server version the plugin is built for.
2. Change `artifactId` and `name` in `pom.xml`.
3. Choose an id and set it in `fream-plugin.properties` and in `ExamplePlugin.ID`.
4. Move the Java files to the package `org.fream.plugins.<id>`, with `_` instead of `-`.
5. Rename the classes. Paths, setting keys, rights and the data store follow `ExamplePlugin.ID`.
6. Change `title` in `fream-client/plugin.json`.

A test fails as long as manifest and `ExamplePlugin.ID` name different ids.

## Build

Needs `fream-plugin-api` in the version `fream.version` of `pom.xml` in the local Maven repository. Download
`fream-plugin-api-<version>.jar` from the [releases of fream-backend](https://github.com/Fream-Project/fream-backend/releases) and install it once:

```bash
mvn install:install-file -Dfile=fream-plugin-api-<version>.jar \
  -DgroupId=org.fream -DartifactId=fream-plugin-api -Dversion=<version> -Dpackaging=jar
```

Alternatively run `./mvnw install -DskipTests` once in a clone of `fream-backend`.

```bash
./mvnw package
```

The jar is written to `target/`. Signing and installing are described on the page "Signing and
distribution" of the documentation.
