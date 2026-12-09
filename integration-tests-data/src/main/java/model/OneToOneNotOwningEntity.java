package model;

import jakarta.persistence.Entity;
import jakarta.persistence.OneToOne;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class OneToOneNotOwningEntity extends ManagedEntity {
    // we don't own this
    @OneToOne(mappedBy = "oneToOneOwning")
    public ExampleEntity exampleEntity;

    public interface Repo extends ManagedRepository<OneToOneNotOwningEntity> {
    }
}
