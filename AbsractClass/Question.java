package AbsractClass;

import java.io.Serializable;

public abstract class Question implements Serializable {

    int id;
    String text;
    String key;

    abstract double evaluate(String response);
}