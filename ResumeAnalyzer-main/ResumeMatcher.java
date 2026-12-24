import java.nio.file.*;
import java.util.*;

public class ResumeMatcher {
    static final Set<String> IGNORE = Set.of("a", "an", "the", "and", "or", "to", "of",
            "in", "for", "with", "on", "is", "are", "we", "you", "our", "your", "will", "be", "as");

    static Set<String> keywords(String file) throws Exception {
        String text = Files.readString(Path.of(file)).toLowerCase();
        Set<String> words = new TreeSet<>(Arrays.asList(text.split("[^a-z0-9+#]+")));
        words.removeAll(IGNORE);
        words.remove("");
        return words;
    }

    public static void main(String[] args) throws Exception {
        Set<String> resume = keywords("resume.txt");
        Set<String> jd = keywords("jd.txt");

        Set<String> matched = new TreeSet<>(jd);
        matched.retainAll(resume);
        Set<String> missing = new TreeSet<>(jd);
        missing.removeAll(resume);

        int score = jd.isEmpty() ? 0 : matched.size() * 100 / jd.size();
        System.out.println("Match Score: " + score + "%");
        System.out.println("Matched: " + matched);
        System.out.println("Missing: " + missing);
    }
}