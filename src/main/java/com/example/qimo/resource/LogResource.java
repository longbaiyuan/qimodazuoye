package com.example.qimo.resource;

import com.example.qimo.model.OperationLog;
import com.example.qimo.model.PageResult;
import com.example.qimo.service.LogService;
import com.example.qimo.util.AuthContext;
import com.example.qimo.util.Statuses;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.MediaType;

@Path("/logs")
@Produces(MediaType.APPLICATION_JSON)
public class LogResource {

    @GET
    public PageResult<OperationLog> list(@QueryParam("keyword") String keyword,
                                         @QueryParam("module") String module,
                                         @QueryParam("page") Integer page,
                                         @QueryParam("size") Integer size,
                                         @Context HttpHeaders headers) {
        AuthContext.requireRole(headers, Statuses.ROLE_ADMIN);
        return LogService.list(keyword, module, page, size);
    }
}
