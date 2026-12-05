# Blue Moon Apartments

Blue Moon Apartments is a web-based apartment management system with separate resident and property management portals. Residents can review account and lease information, manage payment records, submit maintenance requests, and read property updates. Property staff can manage apartments, residents, payments, maintenance, and account access.

## Contents

- [Project overview](#project-overview)
- [Features](#features)
- [Technology](#technology)
- [Requirements](#requirements)
- [Run locally](#run-locally)
- [Database configuration](#database-configuration)
- [Resident account activation](#resident-account-activation)
- [Payments and sensitive information](#payments-and-sensitive-information)
- [Tests](#tests)
- [Project structure](#project-structure)
- [Deployment](#deployment)
- [Security notes](#security-notes)

## Project overview

The application is built with Java and Spring Boot. It uses Thymeleaf templates to render pages on the server and JDBC-based data access for database operations. Its user interface includes responsive layouts for resident and administrative workflows.

The project includes a local development configuration using an in-memory H2 database. A production database can be configured through the application's Spring datasource settings.

## Features

### Resident portal

Residents can:

- Sign in after their account has been activated.
- View a dashboard with rent, lease, payment, and maintenance information.
- Review monthly rent and charges, saved payment methods, and payment history.
- Submit maintenance requests and track their status.
- Read announcements, community news, and notifications.
- Review lease details and print or save the lease page as a PDF.
- Update contact information and review account security activity.
- Use the Blue Moon Assistant for questions about information available in their account.

### Property management portal

Authorized property staff can:

- Review property and apartment information.
- Search and manage resident and apartment records.
- Monitor apartment availability and unit status.
- Review resident payment information.
- View and manage maintenance requests.
- Manage administrative access and account activation or recovery workflows.

Available actions depend on the staff member's assigned role.

## Technology

- Java 17
- Spring Boot 3.5.7
- Maven
- Thymeleaf
- Spring JDBC
- H2 for local development
- HTML and CSS

## Requirements

Install the following before starting:

- Java Development Kit (JDK) 17
- Apache Maven 3.8 or later

Check your installed versions:

```bash
java -version
mvn -version
```

## Run locally

1. Clone the repository and enter the project directory:

   ```bash
   git clone https://github.com/bzay1729/BlueMoon-Java-VSCode.git
   cd BlueMoon-Java-VSCode
   ```

2. Start the application:

   ```bash
   mvn spring-boot:run
   ```

3. Open the local application in your browser:

   ```text
   http://localhost:8080
   ```

To build the application:

```bash
mvn clean package
```

The packaged application is normally created under `target/`. Run the generated JAR with:

```bash
java -jar target/*.jar
```

If the repository includes a Maven wrapper, you can use `./mvnw` in place of `mvn` on macOS or Linux, or `mvnw.cmd` on Windows.

## Database configuration

Local development is configured to use an in-memory H2 database. In-memory database contents are temporary and are generally cleared when the application stops.

For another database, configure the Spring datasource properties for the chosen database and provide its JDBC driver. Typical Spring Boot environment variable names are:

```text
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
SPRING_DATASOURCE_DRIVER_CLASS_NAME
```

Use the property names and database initialization behavior configured by the application. Do not commit production database credentials, private keys, or other secrets to the repository.

## Resident account activation

New resident accounts are activated with help from leasing office staff. After an application is approved for a unit, staff provide the resident with an activation code. The code expires after 15 minutes. Once activation is complete, the resident can sign in and use the portal independently.

## Payments and sensitive information

Payments in this application are simulated. The application does not charge a real card or bank account. The payment workflow may retain limited payment method details, such as the method type, last digits, and expiration date. Full card numbers and security codes are not stored as payment credentials.

Use test data during development. Do not enter real payment details.

## Tests

Run the project's automated tests with:

```bash
mvn test
```

## Project structure

The application follows the standard Spring Boot Maven layout. Key application resources are located under `src/main/resources`.

```text
src/
└── main/
    ├── java/                         Java application code
    └── resources/
        ├── templates/                Thymeleaf page templates
        └── static/
            ├── css/                  Stylesheets
            └── ...                   Other static assets and configuration
```

The exact Java package and class organization can vary by branch. Refer to the source tree for the current implementation.

## Deployment

The application can be deployed to a Java hosting service that supports Spring Boot applications. For a production deployment:

1. Build the application with `mvn clean package`.
2. Configure the hosting service to use Java 17.
3. Provide a persistent production database and configure the Spring datasource settings.
4. Set required credentials and secrets through the hosting provider's environment variable settings.
5. Start the packaged JAR using `java -jar` and the JAR generated in `target/`.
6. Confirm the service's health and verify key resident and staff workflows after deployment.

Do not use the in-memory H2 database for production data, because its contents are not persistent across application restarts.

## Security notes

- Keep database credentials and other secrets out of source control.
- Use unique, strong passwords for any demonstration accounts.
- Give staff only the permissions needed for their roles.
- Use test data when presenting or demonstrating the application.
- Follow your organization's security and privacy requirements before using real resident information.

## License

No license has been specified for this project.
