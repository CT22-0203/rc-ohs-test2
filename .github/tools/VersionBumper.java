import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * After a local official release, records the published version as the RC base
 * and advances the next release version by one PATCH in build.properties and ivy.xml.
 *
 * Usage: java VersionBumper <published-version>
 */
public final class VersionBumper {

    private VersionBumper() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: VersionBumper <published-version>");
        }

        String published = args[0];
        // Ignore any -rc.N+hash suffix if a descriptor was left in RC form.
        String base = published.split("-", 2)[0].split("\\+", 2)[0];
        String[] parts = base.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Expected MAJOR.MINOR.PATCH, got: " + published);
        }

        int patch = Integer.parseInt(parts[2]) + 1;
        String next = parts[0] + "." + parts[1] + "." + patch;

        // release.version = the version just published (base for publish-rc).
        setProperty("release.version", published);
        // version = the next official release to publish.
        setProperty("version", next);
        replace("ivy.xml", "revision=\"[^\"]*\"", "revision=\"" + next + "\"");

        System.out.println("Published " + published + "; next release: " + next
                + "; RC base: " + published);
    }

    private static void setProperty(String name, String value) throws IOException {
        Path file = Paths.get("build.properties");
        String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        String regex = "(?m)^" + name.replace(".", "\\.") + "=.*$";
        if (content.contains(name + "=")) {
            content = content.replaceAll(regex, name + "=" + value);
        } else {
            content = content.trim() + "\n" + name + "=" + value + "\n";
        }
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
    }

    private static void replace(String name, String regex, String replacement) throws IOException {
        Path file = Paths.get(name);
        String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        Files.write(file, content.replaceAll(regex, replacement).getBytes(StandardCharsets.UTF_8));
    }
}
