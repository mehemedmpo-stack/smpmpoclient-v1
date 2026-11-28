package com.mehemedmpo.smpmpoclient.client.network;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Talks to the SmpMPO Client backend service (see /backend in this project).
 * The backend is a small, separate web service you deploy yourself - this
 * mod is useless for the "see other SmpMPO Client users" and "shared skin"
 * features until you host it somewhere and put its URL below.
 *
 * Everything here fails SILENTLY (catches exceptions, logs, moves on) so a
 * backend outage never crashes or freezes the game for the player.
 */
public class BackendClient {

    // CHANGE THIS to wherever you deploy /backend (see backend/README.md).
    public static final String BASE_URL = "https://your-backend-url.example.com";

    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .build();

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    /** UUIDs (as strings) of players the backend has told us are currently using SmpMPO Client. */
    private final Set<String> onlineClientUsers = ConcurrentHashMap.newKeySet();

    /** Call periodically (e.g. every 30s) from a tick handler while in a world. */
    public void sendHeartbeat(String playerUuid, String playerName) {
        String json = "{\"uuid\":\"" + playerUuid + "\",\"name\":\"" + escapeJson(playerName) + "\"}";
        Request request = new Request.Builder()
                .url(BASE_URL + "/api/presence/heartbeat")
                .post(RequestBody.create(json, JSON))
                .build();

        HTTP.newCall(request).enqueue(new SilentCallback());
    }

    /** Refreshes the local "who else is using this client" cache. Call every ~15s. */
    public void refreshOnlineUsers() {
        Request request = new Request.Builder()
                .url(BASE_URL + "/api/presence/online")
                .get()
                .build();

        HTTP.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(okhttp3.Call call, IOException e) {
                // Backend unreachable - keep the old cache, don't crash.
            }

            @Override
            public void onResponse(okhttp3.Call call, Response response) {
                try (response) {
                    if (!response.isSuccessful() || response.body() == null) return;
                    String body = response.body().string();
                    // Minimal hand-rolled parsing to avoid pulling in a JSON library
                    // just for one endpoint - expects {"uuids":["...","..."]}.
                    onlineClientUsers.clear();
                    for (String part : body.split("\"uuids\":\\[")[1].split("\\]")[0].split(",")) {
                        String cleaned = part.replace("\"", "").trim();
                        if (!cleaned.isEmpty()) onlineClientUsers.add(cleaned);
                    }
                } catch (Exception ignored) {
                    // Malformed/unexpected response - ignore, try again next refresh.
                }
            }
        });
    }

    public boolean isUsingSmpmpoClient(String playerUuid) {
        return onlineClientUsers.contains(playerUuid);
    }

    /** Looks up a custom skin override URL for a player, or null if they don't have one. */
    public void fetchSkinOverride(String playerUuid, SkinCallback callback) {
        Request request = new Request.Builder()
                .url(BASE_URL + "/api/skins/" + playerUuid)
                .get()
                .build();

        HTTP.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(okhttp3.Call call, IOException e) {
                callback.onResult(null);
            }

            @Override
            public void onResponse(okhttp3.Call call, Response response) {
                try (response) {
                    if (response.code() == 404 || response.body() == null) {
                        callback.onResult(null);
                        return;
                    }
                    String body = response.body().string();
                    String url = body.split("\"textureUrl\":\"")[1].split("\"")[0];
                    callback.onResult(url);
                } catch (Exception e) {
                    callback.onResult(null);
                }
            }
        });
    }

    /** Uploads a new skin for the player (PNG bytes) to the backend. */
    public void uploadSkin(String playerUuid, byte[] pngBytes, UploadCallback callback) {
        RequestBody body = RequestBody.create(pngBytes, MediaType.parse("image/png"));
        Request request = new Request.Builder()
                .url(BASE_URL + "/api/skins/" + playerUuid)
                .put(body)
                .build();

        HTTP.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(okhttp3.Call call, IOException e) {
                callback.onResult(false);
            }

            @Override
            public void onResponse(okhttp3.Call call, Response response) {
                callback.onResult(response.isSuccessful());
                response.close();
            }
        });
    }

    public interface SkinCallback { void onResult(String textureUrlOrNull); }
    public interface UploadCallback { void onResult(boolean success); }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static class SilentCallback implements okhttp3.Callback {
        @Override public void onFailure(okhttp3.Call call, IOException e) { /* ignore */ }
        @Override public void onResponse(okhttp3.Call call, Response response) { response.close(); }
    }
}
