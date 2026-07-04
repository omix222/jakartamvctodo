package com.example.mvctodo;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@ApplicationScoped
@Transactional
public class TodoService {

    @PersistenceContext
    private EntityManager em;

    public List<Todo> findAll() {
        return em.createQuery("SELECT t FROM Todo t ORDER BY t.createdAt", Todo.class)
                .getResultList();
    }

    public void add(String title) {
        Todo todo = new Todo();
        todo.setTitle(title);
        todo.setCreatedAt(LocalDateTime.now());
        em.persist(todo);
    }

    public void toggle(Long id) {
        Todo todo = em.find(Todo.class, id);
        if (todo != null) {
            todo.setCompleted(!todo.isCompleted());
        }
    }

    public void delete(Long id) {
        Todo todo = em.find(Todo.class, id);
        if (todo != null) {
            em.remove(todo);
        }
    }
}
