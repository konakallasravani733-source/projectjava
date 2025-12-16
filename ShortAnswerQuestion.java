import java.util.regex.*;

public class ShortAnswerQuestion extends Question {

    double marks;

    public ShortAnswerQuestion(int id, String text,
                               String key, double marks) {

        this.id = id;
        this.text = text;
        this.key = key;
        this.marks = marks;
    }

    @Override
    double evaluate(String response) {
        if (response == null) return 0;

        Pattern p = Pattern.compile(key, Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(response);

        return m.find() ? marks : marks * 0.25;
    }
}