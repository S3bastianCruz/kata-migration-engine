package org.acme.controller;

import io.smallrye.common.annotation.Identifier;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.model.BaseHeaders;
import org.acme.model.TranspileBody;
import org.acme.model.TranspileBodyResponse;
import org.acme.service.transpile.TranspileCode;


@Path("/V1/convert")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class TranspileController {

    @Inject
    @Any
    Instance<TranspileCode> transpile;


    @POST
    @Path("/code")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response transpileCode(
            @BeanParam BaseHeaders headers, TranspileBody request) {
        try {
            var transpileInstance = transpile.select(Identifier.Literal.of(request.getLanguage().toUpperCase()));
            var codeBlocks = transpileInstance.get().parse(request.getCode(), request.getTargetLanguage());
            return Response.ok(TranspileBodyResponse.builder().parseResult(codeBlocks.toString()).build()).build();
        } catch (Exception e) {
            throw new WebApplicationException(Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build());
        }
    }
}
