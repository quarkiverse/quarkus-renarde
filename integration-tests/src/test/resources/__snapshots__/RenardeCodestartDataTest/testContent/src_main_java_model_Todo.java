package model;

import java.util.Date;

import jakarta.persistence.Entity;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class Todo extends ManagedEntity {

    public String task;
    public Date completed;
    
    // Quarkus Data generates the persistence operations on the injectable Todo.Repo repository, and
    // the entity itself can be persisted via todo.persist()
    public interface Repo extends ManagedRepository<Todo> {
    }
}
