import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;
public class project {
     public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);
        ExamEngine engine = new ExamEngine();

        System.out.println("CLI Exam System");
        System.out.println("Commands:");
        System.out.println("load questions.csv key.csv");
        System.out.println("start <minutes>");
        System.out.println("exit");

        while (true) {
            System.out.print(">> ");
            String input = sc.nextLine().trim();
            String[] cmd = input.split("\\s+");

            try {
                switch (cmd[0]) {

                    case "load":
                        if (cmd.length < 3) {
                            System.out.println("Usage: load");
                            break;
                        }
                        engine.loadQuestions(cmd[1], cmd[2]);
                        break;

                    case "start":
                        if (cmd.length < 2) {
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

/* ===================== EXAM ENGINE ===================== */
class ExamEngine {

    private List<Question> questions = new ArrayList<>();
    private Map<Integer, String> responses = new HashMap<>();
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

            String[] q = qLine.split(",");
            String[] k = kLine.split(",");

            if (q[1].equalsIgnoreCase("MCQ")) {
                questions.add(new MCQQuestion(
                        id,
                        q[0],
                        k[0],
                        Double.parseDouble(k[1]),
                        Double.parseDouble(k[2])
                ));
            } else {
                questions.add(new ShortAnswerQuestion(
                        id,
                        q[0],
                        k[0],
                        Double.parseDouble(k[1])
                ));
            }
            id++;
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

        try {
            for (Question q : questions) {

                if (timer.isExpired()) {
                    System.out.println("\n⏰ Time expired! Auto-submitting...");
                    submit();
                    return;
                }

                System.out.println("\nQ" + q.id + ": " + q.text);
                System.out.print("Answer: ");

                String ans = sc.nextLine();
                responses.put(q.id, ans);

                autoSave();   // ✅ AUTO SAVE
            }

            System.out.println("\n✔ Exam completed. Auto-submitting...");
            submit();

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void autoSave() throws IOException {
        ObjectOutputStream out =
                new ObjectOutputStream(new FileOutputStream("autosave.dat"));
        out.writeObject(responses);
        out.close();
    }

    private void submit() throws Exception {

    if (timer != null && timer.isExpired())
        throw new Exception();

        double total = questions.stream()
                .mapToDouble(q -> q.evaluate(responses.get(q.id)))
                .sum();

        
        System.out.println("\n🎯 FINAL SCORE: " + total);

        writeReview();
        exportResults(total);

        System.out.println("📁 Results saved (scores.csv, review_log.txt)");
    }

    private void exportResults(double total) throws IOException {
        BufferedWriter bw = new BufferedWriter(new FileWriter("scores.csv"));
        bw.write("TotalScore\n");
        bw.write(total + "\n");
        bw.close();
        System.out.println("Exported scores.csv");
    }

    private void writeReview() throws IOException {
        BufferedWriter bw = new BufferedWriter(new FileWriter("review_log.txt"));

        for (Question q : questions) {
            double s = q.evaluate(responses.get(q.id));
            if (s <= 0) {
                bw.write("Wrong: " + q.text + "\n");
            }
        }
        bw.close();
    }
}

/* ===================== TIMER ===================== */
interface TimerService {
    void start();
    boolean isExpired();
}

class CountdownTimer implements TimerService {

    private long end;

    CountdownTimer(int minutes) {
        end = System.currentTimeMillis() + minutes * 60_000;
    }

    public void start() {
        System.out.println("⏱ Timer started");
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > end;
    }
}

/* ===================== QUESTIONS ===================== */
abstract class Question implements Serializable {
    int id;
    String text;
    String key;

    abstract double evaluate(String response);
}

/* -------- MCQ -------- */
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

/* -------- SHORT ANSWER -------- */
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
        Matcher m = p.matcher(response);

        return m.find() ? marks : marks * 0.25;
    }
}