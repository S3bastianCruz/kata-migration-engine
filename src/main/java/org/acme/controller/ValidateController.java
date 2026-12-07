package org.acme.controller;

import jakarta.inject.Inject;
import jakarta.ws.rs.BeanParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.model.BaseHeaders;
import org.acme.model.ValidateBody;
import org.acme.model.CheckCode;
import org.acme.service.languageDetector.LanguageDetector;

import java.util.Optional;

@Path("/V1/check")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ValidateController {

    @Inject
    LanguageDetector detector;

    @POST
    @Path("/code")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response checkFile(
            @BeanParam BaseHeaders headers, ValidateBody request) {
        try {
            return Response.ok().entity(CheckCode
                    .builder()
                    .language(detector.detect(request.getCode()))
                    .checkSyntax(true)
                    .build()).build();
        } catch (Exception e) {
            return Response.status(500).entity(CheckCode
                    .builder()
                    .language(Optional.empty())
                    .checkSyntax(false)
                    .build()).build();
        }
    }
}
