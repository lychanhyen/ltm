package quizgame.common;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class JsonCodec {

    private static final Gson GSON = new Gson();

    private JsonCodec() {
    }

    public static String encode(String type, Object payload) {
        JsonObject root = new JsonObject();
        root.addProperty("type", type);
        root.add("data", GSON.toJsonTree(payload == null ? new JsonObject() : payload));
        return GSON.toJson(root);
    }

    public static Message decode(String line) {
        JsonObject root = JsonParser.parseString(line).getAsJsonObject();
        String type = root.has("type") ? root.get("type").getAsString() : "";
        String data = root.has("data") ? root.get("data").toString() : "{}";
        return new Message(type, data);
    }

    public static <T> T payload(Message message, Class<T> type) {
        return GSON.fromJson(message.data, type);
    }
}
