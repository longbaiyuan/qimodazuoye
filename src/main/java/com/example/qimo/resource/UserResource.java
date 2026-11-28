package com.example.qimo.resource;

import com.example.qimo.model.PageResult;
import com.example.qimo.model.User;
import com.example.qimo.service.UserService;
import com.example.qimo.util.AuthContext;
import com.example.qimo.util.Statuses;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.MediaType;

import java.util.LinkedHashMap;
import java.util.Map;

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserResource {

    @GET
    public PageResult<User> list(@QueryParam("keyword") String keyword,
                                 @QueryParam("role") String role,
                                 @QueryParam("page") Integer page,
                                 @QueryParam("size") Integer size,
                                 @Context HttpHeaders headers) {
        AuthContext.requireRole(headers, Statuses.ROLE_ADMIN);
        return UserService.list(keyword, role, page, size);
    }

    @POST
    public User create(User user, @Context HttpHeaders headers) {
        User operator = AuthContext.requireRole(headers, Statuses.ROLE_ADMIN);
        return UserService.create(user, operator);
    }

    @PUT
    @Path("/{id}")
    public User update(@PathParam("id") Long id, User user, @Context HttpHeaders headers) {
        User operator = AuthContext.requireRole(headers, Statuses.ROLE_ADMIN);
        return UserService.update(id, user, operator);
    }

    @DELETE
    @Path("/{id}")
    public Map<String, Object> delete(@PathParam("id") Long id, @Context HttpHeaders headers) {
        User operator = AuthContext.requireRole(headers, Statuses.ROLE_ADMIN);
        UserService.delete(id, operator);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", "用户已删除");
        return result;
    }
}
