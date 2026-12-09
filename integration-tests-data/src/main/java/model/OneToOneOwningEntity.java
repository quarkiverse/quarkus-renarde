package model;

import jakarta.persistence.Entity;
import jakarta.persistence.OneToOne;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class OneToOneOwningEntity extends ManagedEntity {
    // we own this
    @OneToOne
    public ExampleEntity exampleEntity;

    public interface Repo extends ManagedRepository<OneToOneOwningEntity> {
    }
}
