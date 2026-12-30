package software.ulpgc.chess.infrastructure.adapters;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import io.javalin.http.Context;
import software.ulpgc.chess.architecture.Operation;

import java.util.Map;

public class JavalinContextInput implements Operation.Input {
    private final Context context;
    private final Map<String, String> overrides;
    private final JsonObject jsonBody;

    public JavalinContextInput(Context context, Gson gson) {
        this(context, gson, Map.of());
    }

    public JavalinContextInput(Context context, Gson gson, Map<String, String> overrides) {
        this.context = context;
        this.overrides = overrides;
        String body = context.body();
        this.jsonBody = (body != null && body.startsWith("{"))
                ? gson.fromJson(body, JsonObject.class)
                : null;
    }

    @Override
    public String get(String key) {
        if (overrides.containsKey(key)) return overrides.get(key);
        if ("body".equals(key)) return context.body();
        if (jsonBody != null && jsonBody.has(key) && !jsonBody.get(key).isJsonNull()) {
            return jsonBody.get(key).getAsString();
        }
        String pathParam = context.pathParamMap().get(key);
        if (pathParam != null) return pathParam;
        String queryParam = context.queryParam(key);
        if (queryParam != null) return queryParam;
        return context.header(key);
    }
}
