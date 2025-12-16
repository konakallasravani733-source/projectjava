package examengine;

import java.io.*;
import java.util.*;
import java.util.regex.*;


public class UniversityExamEngine {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);
        ExamEngine engine = new ExamEngine();

        System.out.println("=== CLI EXAM SYSTEM ===");
        System.out.println("Commands:");
        System.out.println("load <questions.csv> <key.csv>");
        System.out.println("start <minutes>");
        System.out.println("exit");

        while (true) {
            System.out.print("\n>> ");
            String input = sc.nextLine().trim();
            if (input.isEmpty()) continue;

            String[] cmd = input.split("\\s+");

            try {
                switch (cmd[0].toLowerCase()) {

                    case "load":
                        if (cmd.length != 3) {
                            System.out.println("Usage: load questions.csv key.csv");
                            break;
                        }
                        engine.loadQuestions(cmd[1], cmd[2]);
                        break;

                    case "start":
                        if (cmd.length != 2) {
                            System.out.println("Usage: start <minutes>");
                            break;
                        }
                        engine.startExam(Integer.parseInt(cmd[1]));
                        break;

                    case "exit":
                        System.out.println("Exiting system...");
                        return;

                    default:
                        System.out.println("Unknown command");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
}


class ExamEngine {

    private final List<Question> questions = new ArrayList<>();
    private final Map<Integer, String> responses = new HashMap<>();
    private TimerService timer;

    void loadQuestions(String qFile, String kFile) throws IOException {

        questions.clear();
        responses.clear();

        BufferedReader qb = new BufferedReader(new FileReader(qFile));
        BufferedReader kb = new BufferedReader(new FileReader(kFile));

        String qLine, kLine;
        int id = 1;

        while ((qLine = qb.readLine()) != null &&
               (kLine = kb.readLine()) != null) {

            qLine = qLine.trim();
            kLine = kLine.trim();

            if (qLine.isEmpty() || kLine.isEmpty())
                continue;

            String[] q = qLine.split(",");
            String[] k = kLine.split(",");

            if (q.length < 2 || k.length < 2)
                continue;

            String questionText = q[0].trim();
            String type = q[1].trim().toUpperCase();

            try {
                if (type.equals("MCQ")) {

                    if (k.length < 3) continue;

                    double marks = Double.parseDouble(k[1].trim());
                    double negative = Double.parseDouble(k[2].trim());

                    questions.add(new MCQQuestion(
                            id, questionText, k[0].trim(), marks, negative
                    ));

                } else { // SHORT ANSWER

                    double marks = Double.parseDouble(k[1].trim());

                    questions.add(new ShortAnswerQuestion(
                            id, questionText, k[0].trim(), marks
                    ));
                }
                id++;

            } catch (NumberFormatException e) {
                System.out.println("⏭ Skipping invalid row: " + kLine);
            }
        }

        qb.close();
        kb.close();

        System.out.println("✔ Questions loaded: " + questions.size());
    }

    void startExam(int minutes) {

        if (questions.isEmpty()) {
            System.out.println("No questions loaded. Use load first.");
            return;
        }

        timer = new CountdownTimer(minutes);
        timer.start();

        Scanner sc = new Scanner(System.in);

        for (Question q : questions) {

            if (timer.isExpired()) {
                System.out.println("\n⏰ Time expired! Auto-submitting...");
                submit();
                return;
            }

            System.out.println("\nQ" + q.id + ": " + q.text);
            System.out.print("Answer: ");
            responses.put(q.id, sc.nextLine());
        }

        System.out.println("\n✔ Exam completed. Auto-submitting...");
        submit();
    }

    private void submit() {

        double total = questions.stream()
                .mapToDouble(q -> q.evaluate(responses.get(q.id)))
                .sum();

        System.out.println("\n🎯 FINAL SCORE: " + total);

        try {
            exportResults(total);
            writeReview();
        } catch (IOException e) {
            System.out.println("File error: " + e.getMessage());
        }
    }

    private void exportResults(double score) throws IOException {
        BufferedWriter bw = new BufferedWriter(new FileWriter("scores.csv"));
        bw.write("TotalScore\n");
        bw.write(score + "\n");
        bw.close();
    }

    private void writeReview() throws IOException {
        BufferedWriter bw = new BufferedWriter(new FileWriter("review_log.txt"));

        for (Question q : questions) {
            if (q.evaluate(responses.get(q.id)) <= 0) {
                bw.write("Wrong: " + q.text + "\n");
            }
        }
        bw.close();
    }
}


interface TimerService {
    void start();
    boolean isExpired();
}

class CountdownTimer implements TimerService {

    private final long endTime;

    CountdownTimer(int minutes) {
        endTime = System.currentTimeMillis() + minutes * 60_000;
    }

    public void start() {
        System.out.println("⏱ Timer started");
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > endTime;
    }
}


abstract class Question implements Serializable {
    int id;
    String text;
    String key;
    abstract double evaluate(String response);
}


class MCQQuestion extends Question {

    double marks, negative;

    MCQQuestion(int id, String text, String key,
                double marks, double negative) {
        this.id = id;
        this.text = text;
        this.key = key;
        this.marks = marks;
        this.negative = negative;
    }

    double evaluate(String response) {
        if (response == null) return 0;
        return response.equalsIgnoreCase(key) ? marks : -negative;
    }
}


class ShortAnswerQuestion extends Question {

    double marks;

    ShortAnswerQuestion(int id, String text,
                        String key, double marks) {
        this.id = id;
        this.text = text;
        this.key = key;
        this.marks = marks;
    }

    double evaluate(String response) {
        if (response == null) return 0;
        Pattern p = Pattern.compile(key, Pattern.CASE_INSENSITIVE);
        return p.matcher(response).find() ? marks : marks * 0.25;
    }
}
