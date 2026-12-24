import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.*;

public class Web {
    static final Set<String> IGNORE = Set.of("a", "an", "the", "and", "or", "to", "of",
            "in", "for", "with", "on", "is", "are", "we", "you", "our", "your", "will", "be", "as");
    static final String KEY = System.getenv("GROQ_API_KEY");
    static final String MODEL = System.getenv().getOrDefault("GROQ_MODEL", "openai/gpt-oss-20b");

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/", ex -> {
            if (!ex.getRequestURI().getPath().equals("/")) { send(ex, 404, "text/plain", "Not found"); return; }
            send(ex, 200, "text/html", Files.readString(Path.of("index.html")));
        });
        server.createContext("/api/", Web::api);
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("Running on http://localhost:" + port);
    }

    static void api(HttpExchange ex) throws IOException {
        try {
            if (!ex.getRequestMethod().equals("POST")) { send(ex, 405, "text/plain", "POST only"); return; }
            byte[] raw = ex.getRequestBody().readNBytes(60_001);
            if (raw.length > 60_000) { send(ex, 413, "text/plain", "Text bahut lamba hai."); return; }
            Map<String, String> form = new HashMap<>();
            for (String pair : new String(raw, StandardCharsets.UTF_8).split("&")) {
                String[] kv = pair.split("=", 2);
                if (kv.length == 2) form.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
            }
            String resume = form.getOrDefault("resume", "").trim();
            String jd = form.getOrDefault("jd", "").trim();
            if (resume.isEmpty() || jd.isEmpty()) { send(ex, 400, "text/plain", "Resume aur JD dono bharo."); return; }

            String data = "\n\nRESUME:\n" + resume + "\n\nJOB DESCRIPTION:\n" + jd;
            String out = switch (ex.getRequestURI().getPath()) {
                case "/api/match" -> match(resume, jd);
                case "/api/suggest" -> ask("Compare this resume with the job description. Give 5 short "
                        + "suggestions to improve the resume. Do not invent skills. Plain text only." + data);
                case "/api/questions" -> ask("You are an interviewer for a fresher. Ask 5 short interview "
                        + "questions, focusing on required skills that are weak or missing in the resume. "
                        + "Only write the questions. Plain text only." + data);
                default -> null;
            };
            if (out == null) send(ex, 404, "text/plain", "Not found");
            else send(ex, 200, "text/plain", out);
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, "text/plain", "Error: " + e.getMessage());
        }
    }

    static Set<String> keywords(String text) {
        Set<String> words = new TreeSet<>(Arrays.asList(text.toLowerCase().split("[^a-z0-9+#]+")));
        words.removeAll(IGNORE);
        words.remove("");
        return words;
    }

    static String match(String resume, String jd) {
        Set<String> r = keywords(resume), j = keywords(jd);
        Set<String> matched = new TreeSet<>(j);
        matched.retainAll(r);
        Set<String> missing = new TreeSet<>(j);
        missing.removeAll(r);
        int score = j.isEmpty() ? 0 : matched.size() * 100 / j.size();
        return "Match Score: " + score + "%\n\nMatched: " + matched + "\n\nMissing: " + missing;
    }

    static String ask(String prompt) throws Exception {
        if (KEY == null || KEY.isBlank()) return "Server pe GROQ_API_KEY set nahi hai.";
        String body = "{\"model\":\"" + MODEL + "\",\"messages\":[{\"role\":\"user\",\"content\":\""
                + escape(prompt) + "\"}]}";
        var request = HttpRequest.newBuilder(URI.create("https://api.groq.com/openai/v1/chat/completions"))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        var res = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 429) return "Free limit khatam ho gayi, thodi der baad try karo.";
        Matcher m = Pattern.compile("\"content\":\\s*\"((?:[^\"\\\\]++|\\\\.)*+)\"").matcher(res.body());
        return res.statusCode() == 200 && m.find() ? unescape(m.group(1))
                : "AI error " + res.statusCode() + ": " + res.body();
    }

    static String escape(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c == '\n') b.append("\\n");
            else if (c < 32) b.append(' ');
            else b.append(c);
        }
        return b.toString();
    }

    static String unescape(String s) {
        Matcher m = Pattern.compile("\\\\(u[0-9a-fA-F]{4}|.)").matcher(s);
        return m.replaceAll(r -> {
            String e = r.group(1);
            String c = e.equals("n") ? "\n" : e.equals("t") ? "\t"
                    : e.length() == 5 ? String.valueOf((char) Integer.parseInt(e.substring(1), 16)) : e;
            return Matcher.quoteReplacement(c);
        });
    }

    static void send(HttpExchange ex, int code, String type, String text) throws IOException {
        byte[] b = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(code, b.length);
        try (var os = ex.getResponseBody()) { os.write(b); }
    }
}
