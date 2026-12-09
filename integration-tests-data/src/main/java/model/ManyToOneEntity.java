package model;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class ManyToOneEntity extends ManagedEntity {
    @ManyToOne
    public ExampleEntity manyToOne;

    public interface Repo extends ManagedRepository<ManyToOneEntity> {
    }
}
