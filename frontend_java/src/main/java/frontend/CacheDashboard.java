package frontend;

import org.json.JSONObject;

/**
 * Builds a modern HTML cache dashboard from live backend data.
 */
public class CacheDashboard {
    private final CacheClient client;
    private final String frontendJava;
    private final String backendJava;
    private final String branch;

    public CacheDashboard(CacheClient client, String frontendJava, String backendJava, String branch) {
        this.client = client;
        this.frontendJava = frontendJava;
        this.backendJava = backendJava;
        this.branch = branch;
    }

    public String renderHtml() throws Exception {
        JSONObject health = client.getHealth();
        JSONObject version = client.getVersion();
        JSONObject stats = client.getStats();
        JSONObject nodes = client.getNodes();

        String healthStatus = health.optString("status", "unknown");
        String cacheStatus = health.optString("cache", "unknown");

        return "<!DOCTYPE html>\n"
                + "<html lang=\"en\">\n"
                + "<head>\n"
                + "<meta charset=\"utf-8\"/>\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"/>\n"
                + "<title>Cache Dashboard</title>\n"
                + "<style>\n"
                + "@import url('https://fonts.googleapis.com/css2?family=IBM+Plex+Sans:wght@400;600;700&family=Space+Grotesk:wght@500;700&display=swap');\n"
                + ":root{--bg0:#07131f;--bg1:#102433;--line:#234056;--text:#e8f1f6;--muted:#8eabbc;"
                + "--accent:#3dd6c3;--ok:#5ddea0;--bad:#ff7b7b;--panel:#0d1c28;}\n"
                + "*{box-sizing:border-box}body{margin:0;font-family:'IBM Plex Sans',sans-serif;"
                + "background:radial-gradient(1200px 600px at 10% -10%,#16364a 0%,transparent 55%),"
                + "linear-gradient(160deg,var(--bg0),var(--bg1));color:var(--text);min-height:100vh;}\n"
                + "header{padding:32px 36px 8px}h1{margin:0;font-family:'Space Grotesk',sans-serif;"
                + "font-size:clamp(1.8rem,3vw,2.4rem);letter-spacing:.02em}\n"
                + ".brand{color:var(--accent);font-weight:700}.sub{color:var(--muted);margin-top:8px}\n"
                + ".grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:14px;padding:16px 36px}\n"
                + ".card{background:linear-gradient(180deg,#122636,var(--panel));border:1px solid var(--line);"
                + "border-radius:16px;padding:16px;animation:rise .45s ease both}\n"
                + ".card:nth-child(2){animation-delay:.05s}.card:nth-child(3){animation-delay:.1s}"
                + ".card:nth-child(4){animation-delay:.15s}\n"
                + "@keyframes rise{from{opacity:0;transform:translateY(8px)}to{opacity:1;transform:none}}\n"
                + ".label{color:var(--muted);font-size:.75rem;text-transform:uppercase;letter-spacing:.08em}\n"
                + ".value{font-size:1.35rem;margin-top:8px;font-weight:700}.ok{color:var(--ok)}.bad{color:var(--bad)}\n"
                + ".panel{margin:8px 36px 28px;padding:18px;border:1px solid var(--line);border-radius:16px;"
                + "background:rgba(7,19,31,.72)}\n"
                + ".actions{display:flex;gap:10px;flex-wrap:wrap;margin-top:14px}\n"
                + "button,input{font:inherit}input{background:#0a1822;border:1px solid var(--line);color:var(--text);"
                + "border-radius:10px;padding:10px 12px;min-width:160px}\n"
                + "button{background:var(--accent);color:#04221d;border:0;border-radius:10px;padding:10px 16px;"
                + "font-weight:700;cursor:pointer;transition:transform .15s ease,filter .15s ease}\n"
                + "button:hover{transform:translateY(-1px);filter:brightness(1.05)}"
                + "button.secondary{background:#29485c;color:var(--text)}\n"
                + ".meta{color:var(--muted);font-size:.95rem;line-height:1.7}\n"
                + "</style>\n"
                + "</head>\n"
                + "<body>\n"
                + "<header><h1><span class=\"brand\">Distributed Cache</span> Dashboard</h1>"
                + "<div class=\"sub\">Java Distributed Cache / In-Memory Computing</div></header>\n"
                + "<div class=\"grid\">\n"
                + card("Health", healthStatus, "healthy".equalsIgnoreCase(healthStatus) ? "ok" : "bad")
                + card("Cache", cacheStatus, "available".equalsIgnoreCase(cacheStatus) ? "ok" : "bad")
                + card("Nodes", String.valueOf(nodes.optInt("node_count", health.optInt("nodes", 0))), "")
                + card("Entries", String.valueOf(stats.optInt("entry_count")), "")
                + card("Hits", String.valueOf(stats.optLong("hit_count")), "ok")
                + card("Misses", String.valueOf(stats.optLong("miss_count")), "")
                + card("Puts", String.valueOf(stats.optLong("put_count")), "")
                + card("Gets", String.valueOf(stats.optLong("get_count")), "")
                + card("Deletes", String.valueOf(stats.optLong("delete_count")), "")
                + card("Evictions", String.valueOf(stats.optLong("eviction_count")), "")
                + "</div>\n"
                + "<div class=\"panel\">\n"
                + "<div class=\"meta\">Frontend Java: <strong>" + escape(frontendJava)
                + "</strong> | Backend Java: <strong>" + escape(backendJava)
                + "</strong> | Branch: <strong>" + escape(branch)
                + "</strong><br/>Backend URL: <strong>" + escape(client.getBaseUrl())
                + "</strong> | App: <strong>" + escape(version.optString("application"))
                + "</strong> | Nodes: <strong>" + escape(nodes.optString("nodes"))
                + "</strong></div>\n"
                + "<form class=\"actions\" method=\"POST\" action=\"/action/put\">"
                + "<input name=\"key\" placeholder=\"key\" value=\"user:1001\"/>"
                + "<input name=\"value\" placeholder=\"value\" value=\"Visvantha\"/>"
                + "<button type=\"submit\">PUT</button></form>\n"
                + "<form class=\"actions\" method=\"POST\" action=\"/action/get\">"
                + "<input name=\"key\" placeholder=\"key\" value=\"user:1001\"/>"
                + "<button class=\"secondary\" type=\"submit\">GET</button></form>\n"
                + "<form class=\"actions\" method=\"POST\" action=\"/action/delete\">"
                + "<input name=\"key\" placeholder=\"key\" value=\"user:1001\"/>"
                + "<button class=\"secondary\" type=\"submit\">DELETE</button></form>\n"
                + "<div class=\"actions\"><form method=\"GET\" action=\"/\"><button class=\"secondary\" type=\"submit\">Refresh</button></form></div>\n"
                + "</div>\n"
                + "</body></html>";
    }

    public String renderText() throws Exception {
        JSONObject stats = client.getStats();
        JSONObject health = client.getHealth();
        return "health=" + health.optString("status")
                + " hits=" + stats.optLong("hit_count")
                + " misses=" + stats.optLong("miss_count")
                + " entries=" + stats.optInt("entry_count")
                + " fe=" + frontendJava
                + " be=" + backendJava
                + " branch=" + branch;
    }

    private static String card(String label, String value, String cls) {
        return "<div class=\"card\"><div class=\"label\">" + label + "</div>"
                + "<div class=\"value " + cls + "\">" + value + "</div></div>\n";
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
