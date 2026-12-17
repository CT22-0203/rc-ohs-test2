import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Increments the PATCH component in build.properties and ivy.xml after a local
 * official release, so the next publish-release uses the next version.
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

        // Ignore any -rc.N+hash suffix if a descriptor was left in RC form.
        String base = args[0].split("-", 2)[0].split("\\+", 2)[0];
        String[] parts = base.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Expected MAJOR.MINOR.PATCH, got: " + args[0]);
        }

        int patch = Integer.parseInt(parts[2]) + 1;
        String next = parts[0] + "." + parts[1] + "." + patch;

        replace("build.properties", "(?m)^version=.*$", "version=" + next);
        replace("ivy.xml", "revision=\"[^\"]*\"", "revision=\"" + next + "\"");
        System.out.println("Next release version: " + next);
    }

    private static void replace(String name, String regex, String replacement) throws IOException {
        Path file = Paths.get(name);
        String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        Files.write(file, content.replaceAll(regex, replacement).getBytes(StandardCharsets.UTF_8));
    }
}
