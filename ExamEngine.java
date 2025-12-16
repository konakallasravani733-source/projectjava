import java.io.*;
import java.util.*;
import java.util.regex.*;

public class ExamEngine {

    private List<Question> questions = new ArrayList<>();
    private Map<Integer, String> responses = new HashMap<>();
    private TimerService timer;

    public void loadQuestions(String qFile, String kFile) throws IOException {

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

    public void startExam(int minutes) {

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
                try { submit(); } catch (Exception e) {}
                return;
            }

            System.out.println("\nQ" + q.id + ": " + q.text);
            System.out.print("Answer: ");

            String ans = sc.nextLine();
            responses.put(q.id, ans);

            try {
                autoSave();
            } catch (IOException e) {
                System.out.println("Autosave failed");
            }
        }

        System.out.println("\n✔ Exam completed. Auto-submitting...");
        try { submit(); } catch (Exception e) {}
    }

    private void autoSave() throws IOException {
        ObjectOutputStream out =
                new ObjectOutputStream(new FileOutputStream("autosave.dat"));
        out.writeObject(responses);
        out.close();
    }

    private void submit() throws Exception {

        if (timer != null && timer.isExpired())
            throw new Exception("Time expired");

        double total = questions.stream()
                .mapToDouble(q -> q.evaluate(responses.get(q.id)))
                .sum();

        System.out.println("\n🎯 FINAL SCORE: " + total);

        writeReview();
        exportResults();
    }

    private void exportResults() throws IOException {
        BufferedWriter bw = new BufferedWriter(new FileWriter("scores.csv"));
        bw.write("TotalScore\n");
        bw.close();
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