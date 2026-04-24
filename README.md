# Smart Campus Sensor & Room Management API

## Project Description
This project is a RESTful backend service built for the "Smart Campus" initiative. It provides a scalable interface for managing campus infrastructure, specifically focusing on Rooms and their associated Sensors (e.g., CO2 monitors, occupancy trackers). The API is built using Java and JAX-RS (Jersey) to demonstrate industry-standard practices in RESTful architecture and error handling.

## Technology Stack
* **Java 8+**
* **JAX-RS (Jersey Implementation)**
* **Apache Tomcat 9.0+** (Servlet Container) 
* **Maven** (Dependency Management) 

## Prerequisites
* NetBeans IDE
* Apache Tomcat Server configured within NetBeans
* Java Development Kit (JDK) 8 or higher

## Installation & Setup
1. **Clone the Repository:** Download or clone this project to your local machine.
2. **Open in NetBeans:** Go to `File > Open Project` and select the project folder.
3. **Build Project:** Right-click the project name and select **Clean and Build**.
4. **Configure Tomcat:** Ensure Apache Tomcat is added under the `Services` tab in NetBeans.
5. **Run Application:** Right-click the project and select **Run**. The API will be available at: `http://localhost:8080/SmartCampus/api/v1`

## API Resource Map
| Endpoint | Method | Description |
| :--- | :--- | :--- |
| `/` | `GET` | **Discovery:** API metadata and resource links. |
| `/rooms` | `GET/POST` | List all rooms or create a new campus room. |
| `/rooms/{id}`| `GET/DELETE` | View details or remove a room (if empty). |
| `/sensors` | `GET/POST` | Manage sensors with Room ID validation. |
| `/sensors/{id}/readings` | `GET/POST` | **Sub-Resource:** Manage specific sensor data. |

## Sample cURL Commands
Here are five commands to test the API's core functionality:

1. **Test Discovery Endpoint:**
`curl -X GET http://localhost:8080/SmartCampus/api/v1`

2. **Create a Room:**
`curl -X POST -H "Content-Type: application/json" -d '{"id":"LIB-301","name":"Library","capacity":50}' http://localhost:8080/SmartCampus/api/v1/rooms`

3. **Get All Rooms:**
`curl -X GET http://localhost:8080/SmartCampus/api/v1/rooms`

4. **Register a Sensor (Ensure Room LIB-301 exists first):**
`curl -X POST -H "Content-Type: application/json" -d '{"id":"TEMP-001","type":"Temperature","status":"ACTIVE","roomId":"LIB-301"}' http://localhost:8080/SmartCampus/api/v1/sensors`

5. **Filter Sensors by Type:**
`curl -X GET "http://localhost:8080/SmartCampus/api/v1/sensors?type=Temperature"`

---

## Conceptual Report Questions

### Part 1: Service Architecture & Setup
**Q: Explain the default lifecycle of a JAX-RS Resource class. How does this impact in-memory data structures?**
By default, JAX-RS resources are **Request-scoped**. A new instance of a resource class (e.g., `RoomResource`) is created for every single incoming HTTP request and destroyed after the response is sent. Consequently, you cannot store application state (like Lists of Rooms) as instance variables within the resource class itself, or the data will vanish between calls. To prevent data loss, we must use static variables (as seen in our `DataStore` class) to keep the data alive across requests. To prevent race conditions in a production environment, thread-safe collections like `ConcurrentHashMap` should be utilized instead of standard `HashMap`.

**Q: Why is the provision of "Hypermedia" (HATEOAS) considered a hallmark of advanced RESTful design?**
Hypermedia as the Engine of Application State (HATEOAS) allows clients to dynamically navigate the API through provided URIs rather than relying on hardcoded endpoint strings. This significantly benefits client developers because it decouples the client from the server's specific URL structure. If the backend routing changes, the client application won't break, as it simply follows the dynamic `links` provided in responses like our Discovery endpoint.

### Part 2: Room Management
**Q: When returning a list of rooms, what are the implications of returning only IDs versus returning the full room objects?**
Returning only IDs reduces network bandwidth overhead and results in a much smaller JSON payload, which is faster to transmit. However, it requires the client to make subsequent, latency-heavy HTTP requests to fetch the actual details of each room. Returning the full room object requires more upfront bandwidth and server-side processing to serialize the data, but it prevents the "N+1 query problem" by giving the client all necessary data in a single network trip.

**Q: Is the DELETE operation idempotent in your implementation?**
Yes. An operation is idempotent if executing it multiple times leaves the server in the exact same state as executing it once. 
* **1st DELETE:** The room is found and removed (Result: `204 No Content`).
* **2nd DELETE:** The room is already gone. The server finds nothing and returns `404 Not Found`. 
Despite the different HTTP status codes returned to the client, the final server state (the room does not exist) remains identical, fulfilling the definition of idempotency.

### Part 3: Sensor Operations
**Q: Explain the technical consequences if a client attempts to send data in a format other than JSON when `@Consumes(MediaType.APPLICATION_JSON)` is used.**
If a client sends unsupported data (like `text/plain` or `application/xml`), the JAX-RS runtime will intercept the request before it even reaches the method logic and automatically reject it. The server will return an HTTP `415 Unsupported Media Type` error. This acts as a strict firewall, ensuring the method doesn't crash while attempting to parse incompatible payload structures.

**Q: Why is the query parameter approach (`?type=CO2`) considered superior to path parameters (`/type/CO2`) for filtering?**
Path parameters are designed to identify a *specific, unique resource* in a hierarchy (e.g., `/{id}`). Query parameters are designed to sort, filter, or paginate a collection. Using `@QueryParam` is superior for search because a filter is an optional attribute applied to an existing collection, not a uniquely defined entity itself. It logically separates the resource identity (`/sensors`) from the display modifications applied to it.

### Part 4: Deep Nesting with Sub-Resources
**Q: Discuss the architectural benefits of the Sub-Resource Locator pattern.**
* **Complexity Management:** It prevents parent classes (like `SensorResource`) from becoming bloated "God Objects" containing thousands of lines of unrelated logic.
* **Separation of Concerns:** By delegating the path execution to `SensorReadingResource`, the business logic for managing a sensor's metadata is decoupled from the logic managing its fast-moving telemetry data.
* **Reusability:** The `SensorReadingResource` class can be instantiated and reused from other contexts if needed without duplicating code.

### Part 5: Error Handling & Logging
**Q: Why is HTTP 422 often considered more semantically accurate than a standard 404 when the issue is a missing reference inside a valid JSON payload?**
A `404 Not Found` typically implies that the requested URI itself is invalid or missing. A `422 Unprocessable Entity` correctly signals that the client hit the right endpoint and provided properly formatted JSON syntax, but the *logical content* inside that JSON (e.g., referencing a `roomId` that doesn't exist) is fundamentally flawed and cannot be processed.

**Q: From a cybersecurity standpoint, explain the risks associated with exposing internal Java stack traces to external API consumers.**
Stack traces leak sensitive technical information, known as "fingerprinting." An attacker can extract your internal server directory structure, exact library dependencies, and specific framework versions (e.g., Jersey 2.x). They can then cross-reference these versions with known CVE (Common Vulnerabilities and Exposures) databases to exploit unpatched security flaws.

**Q: Why is it advantageous to use JAX-RS filters for logging rather than manually inserting `Logger.info()` inside every single resource method?**
Using a `ContainerRequestFilter` and `ContainerResponseFilter` centralizes the logging logic. This adheres to the DRY (Don't Repeat Yourself) principle and effectively handles "cross-cutting concerns." If you need to change your logging format later, you only change it in one Filter class, rather than hunting down thousands of `Logger.info()` statements scattered across your entire application.
