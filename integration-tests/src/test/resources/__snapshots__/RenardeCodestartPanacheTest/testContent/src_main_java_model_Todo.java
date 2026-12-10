package model;

import java.util.Date;

import jakarta.persistence.Entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
public class Todo extends PanacheEntity {

    public String task;
    public Date completed;
    
    // Panache generates the persistence operations: Todo.listAll(), todo.persist() and so on
}
