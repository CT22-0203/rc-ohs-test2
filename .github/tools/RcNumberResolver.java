import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Prints the next RC sequence number for a base version by looking at the
 * versions already published in GitHub Packages.
 *
 * Usage: java RcNumberResolver <base-version> <maven-package-name>
 *
 * Credentials: GITHUB_ACTOR / GITHUB_TOKEN env vars (CI), or github.user /
 * github.token from github.properties (local).
 */
public final class RcNumberResolver {

    private RcNumberResolver() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            throw new IllegalArgumentException(
                    "Usage: java RcNumberResolver <base-version> <maven-package-name>");
        }

        String base = args[0];
        String pkg = args[1];
        String[] credentials = credentials();
        String url = "https://api.github.com/user/packages/maven/" + pkg + "/versions";

        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        connection.setRequestProperty("User-Agent", "rc-number-resolver");
        connection.setRequestProperty("Authorization", "Basic "
                + Base64.getEncoder().encodeToString(
                        (credentials[0] + ":" + credentials[1]).getBytes(StandardCharsets.UTF_8)));

        String body;
        int status = connection.getResponseCode();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                status < 400 ? connection.getInputStream() : connection.getErrorStream(),
                StandardCharsets.UTF_8))) {
            StringBuilder text = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line).append('\n');
            }
            body = text.toString();
        } finally {
            connection.disconnect();
        }

        if (status >= 400) {
            throw new IOException("GitHub Packages returned HTTP " + status + ": " + body);
        }

        Pattern pattern = Pattern.compile(Pattern.quote(base) + "-rc\\.(\\d+)\\+");
        Matcher matcher = pattern.matcher(body);
        int highest = 0;
        while (matcher.find()) {
            highest = Math.max(highest, Integer.parseInt(matcher.group(1)));
        }
        System.out.println(highest + 1);
    }

    private static String[] credentials() throws IOException {
        String user = System.getenv("GITHUB_ACTOR");
        String token = System.getenv("GITHUB_TOKEN");
        if (user != null && token != null && !user.isEmpty() && !token.isEmpty()) {
            return new String[]{user, token};
        }

        Path file = Paths.get("github.properties");
        if (!Files.exists(file)) {
            throw new IOException("Missing credentials: set GITHUB_ACTOR/GITHUB_TOKEN or github.properties");
        }
        String localUser = null;
        String localToken = null;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            int eq = trimmed.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String key = trimmed.substring(0, eq).trim();
            String value = trimmed.substring(eq + 1).trim();
            if (key.equals("github.user")) {
                localUser = value;
            } else if (key.equals("github.token")) {
                localToken = value;
            }
        }
        if (localUser == null || localToken == null) {
            throw new IOException("github.properties must define github.user and github.token");
        }
        return new String[]{localUser, localToken};
    }
}
