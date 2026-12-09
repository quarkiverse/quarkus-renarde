package io.quarkiverse.renarde.jpa;

import java.util.List;

import jakarta.persistence.EntityManagerFactory;

import org.hibernate.Hibernate;

import io.quarkus.arc.Arc;
import io.quarkus.hibernate.orm.runtime.JPAConfig;
import io.smallrye.mutiny.tuples.Tuple2;

/**
 * Helpers for working with entities using plain Hibernate ORM, without depending on Hibernate ORM with Panache
 * or Quarkus Data.
 */
public class PersistenceUtil {

    /**
     * A persistence unit and its entity manager factory.
     */
    public record PersistenceUnitInfo(String name, EntityManagerFactory emf) {
    }

    /**
     * Returns the identifier of the given entity, whatever its type or persistence unit.
     */
    public static Object getIdentifier(Object entity) {
        Class<?> entityClass = Hibernate.getClass(entity);
        return persistenceUnit(entityClass).emf().getPersistenceUnitUtil().getIdentifier(entity);
    }

    /**
     * Finds the persistence unit in which the given entity class is mapped.
     *
     * @throws IllegalStateException if the entity class is not mapped in any persistence unit
     */
    public static PersistenceUnitInfo persistenceUnit(Class<?> entityClass) {
        List<Tuple2<String, EntityManagerFactory>> factories = Arc.container().instance(JPAConfig.class).get()
                .getEntityManagerFactories();
        for (Tuple2<String, EntityManagerFactory> factory : factories) {
            try {
                factory.getItem2().getMetamodel().entity(entityClass);
                return new PersistenceUnitInfo(factory.getItem1(), factory.getItem2());
            } catch (IllegalArgumentException e) {
                // not mapped in this persistence unit
            }
        }
        throw new IllegalStateException("Entity " + entityClass.getName() + " is not mapped in any persistence unit");
    }
}
