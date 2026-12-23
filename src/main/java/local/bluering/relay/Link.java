// SPDX-License-Identifier: GPL-3.0-only
package local.bluering.relay;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** Parse only the two known NFC links. Never launch a nested URL directly. */
final class Link {
    static final String BASE = "https://render.alipay.com/p/s/ulink/sn?s=dc&scheme=";
    static final String ROUTE = "alipay://nfc/app?id=10000007&actionType=route&codeContent=";
    static final String POS_BASE = "https://render.alipay.com/p/s/ulink/?scene=nfc&scheme=";
    static final String POS_ROUTE = "alipay://nfc/app?id=20002123&appScheme=NFC_PAY_APP&pageParams=";
    private static final String TARGET = "alipays://platformapi/startapp?appId=";
    private static final Pattern CODE = Pattern.compile(
        "https://qr[.]alipay[.]com/[A-Za-z0-9_-]{6,128}([?]noT=[A-Za-z0-9_-]{1,128})?");
    private static final Pattern PARAMS = Pattern.compile(
        "[{]\"k\":\"[A-Za-z0-9_-]{34}\"[}]");
    private static final Pattern ENCODED = Pattern.compile("[A-Za-z0-9%._~-]+");

    private Link() {}

    private static String decode(String text) {
        return URLDecoder.decode(text, StandardCharsets.UTF_8);
    }

    /** The original encoded parameter is preserved byte for byte. */
    private static String resolve(String text) {
        if (text == null || text.length() > 1400) return null;
        boolean pos = text.startsWith(POS_BASE);
        if (!pos && !text.startsWith(BASE)) return null;
        String outer = text.substring((pos ? POS_BASE : BASE).length());
        if (!ENCODED.matcher(outer).matches()) return null;
        try {
            String route = decode(outer);
            String prefix = pos ? POS_ROUTE : ROUTE;
            if (!route.startsWith(prefix)) return null;
            String payload = route.substring(prefix.length());
            if (!ENCODED.matcher(payload).matches()) return null;
            String plain = decode(payload);
            if (pos) {
                if (!PARAMS.matcher(plain).matches()) return null;
                if (!outer.equals(URLEncoder.encode(route, StandardCharsets.UTF_8))) return null;
                if (!payload.equals(URLEncoder.encode(plain, StandardCharsets.UTF_8))) return null;
                return TARGET + "20002123&appScheme=NFC_PAY_APP&pageParams=" + payload;
            }
            if (!CODE.matcher(plain).matches()) return null;
            return TARGET + "10000007&actionType=route&codeContent=" + payload;
        } catch (IllegalArgumentException malformedEncoding) {
            return null;
        }
    }

    static boolean valid(String text) {
        return resolve(text) != null;
    }

    static String deep(String text) {
        String dest = resolve(text);
        if (dest == null) throw new IllegalArgumentException("Unsupported NFC format");
        return dest;
    }
}
