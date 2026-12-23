// SPDX-License-Identifier: GPL-3.0-only
package local.bluering.relay;

import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;

public final class LinkTest {
    private static int count;
    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Case " + (count + 1));
        count++;
    }
    private static void reject(String input) {
        check(!Link.valid(input));
        try {
            Link.deep(input);
            throw new AssertionError("Unexpected launch URL");
        } catch (IllegalArgumentException expected) {
            // No fallback to a browser or to another payment route.
        }
    }
    public static void main(String[] args) {
        String qr = "https://qr.alipay.com/2tsFAKE123456?noT=abcde";
        String good = Link.BASE + encode(Link.ROUTE + encode(qr));
        check(Link.valid(good));
        check(Link.deep(good).equals("alipays://platformapi/startapp?appId=10000007&actionType=route&codeContent=" + encode(qr)));
        reject(good.replace("render.alipay.com", "render.alipay.com.example.org"));
        reject(good.replace("qr.alipay.com", "qr.alipay.com.example.org"));
        reject(good.replace("10000007", "10000008"));
        reject(good + "%26redirect%3Dhttp");
        reject(good + "&extra=1");
        reject(good + "%");
        reject(good.replace("https", "http"));
        reject(Link.BASE + encode(Link.ROUTE + encode(qr + "&x=1")));

        String key = "SAMPLE_".repeat(4) + "123456";
        String json = "{\"k\":\"" + key + "\"}";
        String pos = Link.POS_BASE + encode(Link.POS_ROUTE + encode(json));
        check(pos.length() == 206);
        check(Link.valid(pos));
        check(Link.deep(pos).equals("alipays://platformapi/startapp?appId=20002123&appScheme=NFC_PAY_APP&pageParams=" + encode(json)));
        reject(pos.replace("scene=nfc", "scene=web"));
        reject(pos.replace("NFC_PAY_APP", "OTHER"));
        reject(pos.replace("20002123", "10000007"));
        reject(pos.replace("render.alipay.com", "render.alipay.com@invalid.example"));
        reject(pos.replace(key, key + "a"));
        reject(pos.replace(key, "0123"));
        reject(pos.replace(key, "x".repeat(33) + "%"));
        reject(pos.replace(key, "x".repeat(33) + "%252F"));
        reject(pos + "&scheme=evil");
        reject(pos + "#fragment");
        reject(pos + "%26pageParams%3Dfoo");
        reject(Link.POS_BASE + encode(Link.POS_ROUTE + encode(json.replace("}", ",\"url\":\"x\"}"))));
        reject(Link.POS_BASE + encode(Link.POS_ROUTE + encode(encode(json))));
        reject(Link.POS_BASE + encode(Link.ROUTE + encode(qr)));
        reject(null);
        reject("");
        reject("x".repeat(1500));
        System.out.println(count + " checks passed");
    }
}
