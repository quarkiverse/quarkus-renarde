package model;

{#if input.selected-extensions-ga.contains('io.quarkus:quarkus-data-hibernate')}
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
{#else if input.selected-extensions-ga.contains('io.quarkus:quarkus-hibernate-orm-panache')}
import java.util.Date;

import jakarta.persistence.Entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
public class Todo extends PanacheEntity {

    public String task;
    public Date completed;
    
    // Panache generates the persistence operations: Todo.listAll(), todo.persist() and so on
}
{#else}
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
}{/if}