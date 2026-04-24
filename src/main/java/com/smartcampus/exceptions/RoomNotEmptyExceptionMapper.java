/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.smartcampus.exceptions;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

@Provider
public class RoomNotEmptyExceptionMapper implements ExceptionMapper<RoomNotEmptyException> {
    @Override
    public Response toResponse(RoomNotEmptyException exception) {
        String jsonError = "{\"error\": \"Conflict\", \"message\": \"" + exception.getMessage() + "\", \"status\": 409}";
        return Response.status(Response.Status.CONFLICT)
                .entity(jsonError)
                .type(MediaType.APPLICATION_JSON)
                .build();
    }
}
