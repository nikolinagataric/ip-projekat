package ba.prakse.company.api;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.http.HttpClient;
import java.time.Duration;

// Ovdje u serverskoj sesiji portala držim podatke potrebne za povezivanje s backend sesijom.
public final class BackendSession {
    private final CookieManager cookieManager = new CookieManager(null, CookiePolicy.ACCEPT_ORIGINAL_SERVER);
    private final HttpClient httpClient;

    public BackendSession(Duration connectTimeout) {
        httpClient = HttpClient.newBuilder()
                .cookieHandler(cookieManager)
                .connectTimeout(connectTimeout)
                .build();
    }

    HttpClient httpClient() {
        return httpClient;
    }

    void clearCookies() {
        cookieManager.getCookieStore().removeAll();
    }
}
