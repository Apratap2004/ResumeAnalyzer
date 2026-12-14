import java.util.Scanner;

public class App {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.println("\n=== AI Resume Analyzer ===");
            System.out.println("1. Match Score");
            System.out.println("2. AI Suggestions");
            System.out.println("3. Interview Questions");
            System.out.println("4. Exit");
            System.out.print("Choice: ");

            String choice = sc.nextLine().trim();
            if (choice.equals("1")) ResumeMatcher.main(args);
            else if (choice.equals("2")) AiSuggestion.main(args);
            else if (choice.equals("3")) InterviewQuestions.main(args);
            else if (choice.equals("4")) break;
            else System.out.println("1 se 4 ke beech number likho.");
        }
    }
}