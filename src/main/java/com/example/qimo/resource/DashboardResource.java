package com.example.qimo.resource;

import com.example.qimo.model.User;
import com.example.qimo.service.DashboardService;
import com.example.qimo.util.AuthContext;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.MediaType;

import java.util.Map;

@Path("/dashboard")
@Produces(MediaType.APPLICATION_JSON)
public class DashboardResource {

    @GET
    public Map<String, Object> stats(@Context HttpHeaders headers) {
        User user = AuthContext.require(headers);
        return DashboardService.stats(user);
    }
}
