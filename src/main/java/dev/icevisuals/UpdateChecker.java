package dev.icevisuals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;

/** GitHub's published latest stable release is the only update source. */
public final class UpdateChecker {
    public static final String RELEASES_URL = "https://github.com/anistatana112-svg/IceVisuals/releases";
    private static final String LATEST_API = "https://api.github.com/repos/anistatana112-svg/IceVisuals/releases?per_page=100";
    private static final Pattern NUMBERS = Pattern.compile("\\d+");
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NORMAL).build();

    public enum State { NOT_CHECKED, CHECKING, NO_RELEASES, CURRENT, NEW_VERSION, ERROR }
    public record Release(String version, String title, String changes, String url) {}

    private volatile State state = State.NOT_CHECKED;
    private volatile Release release;
    private volatile String errorMessage = "";
    private final String currentVersion = FabricLoader.getInstance()
        .getModContainer("icevisuals").orElseThrow().getMetadata().getVersion().getFriendlyString();

    public State state() { return state; }
    public Release release() { return release; }
    public String errorMessage() { return errorMessage; }
    public String currentVersion() { return currentVersion; }

    public synchronized void check() {
        if (state == State.CHECKING) return;
        state = State.CHECKING;
        errorMessage = "";
        HttpRequest request = HttpRequest.newBuilder(URI.create(LATEST_API))
            .timeout(Duration.ofSeconds(8))
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "IceVisuals-Mod")
            .GET().build();

        HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .whenComplete((response, failure) -> {
                if (failure != null) {
                    errorMessage = "Нет соединения с GitHub";
                    state = State.ERROR;
                    return;
                }
                if (response.statusCode() == 404) {
                    release = null;
                    state = State.NO_RELEASES;
                    return;
                }
                if (response.statusCode() != 200) {
                    errorMessage = "GitHub API: HTTP " + response.statusCode();
                    state = State.ERROR;
                    return;
                }
                try {
                    JsonObject json = null;
                    for(var item:JsonParser.parseString(response.body()).getAsJsonArray()){var candidate=item.getAsJsonObject();if(!candidate.get("draft").getAsBoolean()&&!candidate.get("prerelease").getAsBoolean()&&read(candidate,"tag_name").matches("free-v[0-9]+(?:\\.[0-9]+)*")&&(json==null||compareVersions(read(candidate,"tag_name").substring(5),read(json,"tag_name").substring(5))>0))json=candidate;}
                    if(json==null){release=null;state=State.NO_RELEASES;return;}
                    String version = read(json, "tag_name").substring(5);
                    String title = read(json, "name");
                    String changes = read(json, "body");
                    String url = read(json, "html_url");
                    if (!url.startsWith(RELEASES_URL + "/tag/")) url = RELEASES_URL;
                    release = new Release(version, title.isBlank() ? version : title,
                        changes.isBlank() ? "Описание обновления не указано." : changes, url);
                    state = compareVersions(version, currentVersion) > 0
                        ? State.NEW_VERSION : State.CURRENT;
                } catch (Exception e) {
                    errorMessage = "Не удалось прочитать ответ GitHub";
                    state = State.ERROR;
                }
            });
    }
    private static String read(JsonObject json, String name) {
        return json.has(name) && !json.get(name).isJsonNull() ? json.get(name).getAsString() : "";
    }
    /** Compare numeric release sections; tags such as v1.2.3 are accepted. */
    static int compareVersions(String a, String b) {
        int[] left = parts(a), right = parts(b);
        for (int i = 0; i < Math.max(left.length, right.length); i++) {
            int l = i < left.length ? left[i] : 0;
            int r = i < right.length ? right[i] : 0;
            if (l != r) return Integer.compare(l, r);
        }
        return 0;
    }
    private static int[] parts(String version) {
        String clean = version.replaceFirst("^[vV]", "").split("[-+]")[0];
        String[] parts = clean.split("\\.");
        int[] values = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            Matcher m = NUMBERS.matcher(parts[i]);
            values[i] = m.find() ? Integer.parseInt(m.group()) : 0;
        }
        return values;
    }
}
