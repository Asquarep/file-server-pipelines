# nomis-file-server

## System Requirements

### Prerequisites to Install
- IDE of choice (IntelliJ, Eclipse, etc.)
- Java 21+
- PostgreSQL 14+

## Run in Development Environment

### How to Install Dependencies
1. Install Java 17+
2. Install PostgreSQL 14+
3. Clone the git repository:
    ```bash
    git clone https://github.com/Data-Fi-Nigeria-Nomis/Central-NOMIS-Fileserver.git
    ```
4. Open the project in your IDE of choice.


### Update Configuration File
1. Update database access details in `file-upload-config.yml` file.
2. Update other Maven application properties as required.

### Run Build and Install Commands
1. Run Maven clean install from the root directory:
    ```bash
    mvn clean install
    ```

## How to Package for Production Environment
1. Run Maven package command:
    ```bash
    mvn clean package
    ```

## Launch Packaged JAR File
1. Launch the JAR file:
    ```bash
    java -jar <path-to-jar-file>
    ```
2. Optionally, run with memory allocation:
    ```bash
    java -jar -Xms4096M -Xmx6144M <path-to-jar-file>
    ```

## Access Swagger Documentation
- Visit the application at the configured port (example below):
    ```
    http://localhost:8080/swagger-ui.html#/
    ```

## Access Application Logs
- Application logs can be accessed in the `application-debug` folder.

## Authors & Acknowledgments
### Main contributors
- Emeka https://github.com/drjavanew
- Peter Abiodun https://github.com/peterabiodun
- Tyav Barnabas https://github.com/tyavbarnabas