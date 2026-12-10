package model;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Todo {

    public String task;
    public Date completed;
    
    // Mocking of existing data, this would normally be in your DB and go via Hibernate
    private static final List<Todo> all = new ArrayList<>();
    
    public static List<Todo> listAll(){
        return all;
    }

    public void persist() {
        all.add(this);
    }
}