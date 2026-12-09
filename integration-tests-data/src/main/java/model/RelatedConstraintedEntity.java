package model;

import jakarta.persistence.Entity;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class RelatedConstraintedEntity extends ManagedEntity {

    public interface Repo extends ManagedRepository<RelatedConstraintedEntity> {
    }
}
