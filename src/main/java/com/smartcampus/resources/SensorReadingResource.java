/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.smartcampus.resources;

import javax.ws.rs.*;
import javax.ws.rs.core.*;
import com.smartcampus.models.SensorReading;
import com.smartcampus.repository.DataStore;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Produces(MediaType.APPLICATION_JSON)
public class SensorReadingResource {
    private String sensorId;

    public SensorReadingResource(String sensorId) {
        this.sensorId = sensorId;
    }

    @GET
    public List<SensorReading> getReadings() {
        if (!DataStore.sensors.containsKey(sensorId)) {
            throw new NotFoundException("Sensor not found");
        }
        // Return the list of readings, or an empty list if none exist yet
        return DataStore.readings.getOrDefault(sensorId, new ArrayList<>());
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response addReading(SensorReading reading) {
        if (!DataStore.sensors.containsKey(sensorId)) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }

        if ("MAINTENANCE".equalsIgnoreCase(DataStore.sensors.get(sensorId).getStatus())) {
            throw new com.smartcampus.exceptions.SensorUnavailableException("Sensor is disconnected for maintenance and cannot accept readings.");
        }

        reading.setId(UUID.randomUUID().toString());
        reading.setTimestamp(System.currentTimeMillis());

        // Update parent Sensor's currentValue
        DataStore.sensors.get(sensorId).setCurrentValue(reading.getValue());

        // Save the reading to the DataStore
        DataStore.readings.putIfAbsent(sensorId, new ArrayList<>());
        DataStore.readings.get(sensorId).add(reading);

        return Response.status(Response.Status.CREATED).entity(reading).build();
    }
}