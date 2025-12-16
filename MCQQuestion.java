public class MCQQuestion extends Question {

    double marks;
    double negative;

    public MCQQuestion(int id, String text, String key,
                       double marks, double negative) {

        this.id = id;
        this.text = text;
        this.key = key;
        this.marks = marks;
        this.negative = negative;
    }

    @Override
    double evaluate(String response) {
        if (response == null) return 0;
        return response.equalsIgnoreCase(key) ? marks : -negative;
    }
}