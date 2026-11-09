# Blue Moon Apartments — Java starter

Open this folder in VS Code. It uses Java 17 and Maven. Install the Extension Pack for Java and Maven, then run `mvn spring-boot:run` from the project folder and open http://localhost:8080.

Architecture follows your submitted design: HTML/CSS presentation → Java service/problem-domain layer → DAO + JDBC → relational SQL database. Spring Boot handles the web server and routing; Thymeleaf renders HTML; Spring JDBC is used for DAO database access.

The current starter page is the first foundation only. The SQL connection is not configured yet; we will map your existing schema before connecting Neon. Keep database credentials in environment variables and never commit them.
