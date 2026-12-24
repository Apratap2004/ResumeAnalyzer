import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.regex.*;

public class InterviewQuestions {
    public static void main(String[] args) throws Exception {
        String prompt = "You are an interviewer for a fresher. Using the resume and job description, "
                + "ask 5 short interview questions. Focus on required skills that are weak or missing "
                + "in the resume. Only write the questions.\n\n"
                + "RESUME:\n" + Files.readString(Path.of("resume.txt"))
                + "\n\nJOB DESCRIPTION:\n" + Files.readString(Path.of("jd.txt"));

        String body = "{\"model\":\"llama3.2\",\"stream\":false,\"prompt\":\"" + escape(prompt) + "\"}";

        var request = HttpRequest.newBuilder(URI.create("http://localhost:11434/api/generate"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        System.out.println("Questions ban rahe hain, thoda wait karo...");
        String json = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString()).body();

        Matcher m = Pattern.compile("\"response\":\"((?:[^\"\\\\]++|\\\\.)*+)\"").matcher(json);
        System.out.println(m.find() ? unescape(m.group(1)) : "Error: " + json);
    }

    static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r", "").replace("\n", "\\n").replace("\t", "\\t");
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
}