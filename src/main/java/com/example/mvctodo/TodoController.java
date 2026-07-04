package com.example.mvctodo;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.mvc.Controller;
import jakarta.mvc.Models;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;

@Controller
@Path("todos")
@RequestScoped
public class TodoController {

    @Inject
    private Models models;

    @Inject
    private TodoService todoService;

    @GET
    public String list() {
        models.put("todos", todoService.findAll());
        return "todos.html";
    }

    @POST
    @Path("add")
    public String add(@FormParam("title") String title) {
        if (title != null && !title.isBlank()) {
            todoService.add(title.trim());
        }
        return "redirect:/todos";
    }

    @POST
    @Path("{id}/toggle")
    public String toggle(@PathParam("id") Long id) {
        todoService.toggle(id);
        return "redirect:/todos";
    }

    @POST
    @Path("{id}/delete")
    public String delete(@PathParam("id") Long id) {
        todoService.delete(id);
        return "redirect:/todos";
    }
}
