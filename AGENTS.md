# Resume Analyzer — Agent Rules

## Tech Stack Rules
- Language: Java 17 ONLY. Never use Kotlin or Groovy.
- Build: Maven ONLY. Never suggest Gradle.
- PDF: Apache PDFBox 3.x ONLY. Use Loader.loadPDF(), NOT PDDocument.load().
- HTTP Client: OkHttp 4.x ONLY. Never use RestTemplate or WebClient.
- JSON: Gson 2.10.1 ONLY for all JSON operations.
- GUI: JavaFX 21 ONLY. Never suggest Swing or AWT.
- Storage: Local JSON files ONLY via FileStorageService.
  NEVER suggest MongoDB, MySQL, PostgreSQL, H2, or any database.
  NEVER add any database driver to pom.xml.

## Coding Standards
- All API keys MUST come from @Value injected from application.properties.
  Never hardcode any key, URL, or credential anywhere.
- All JavaFX UI updates MUST be inside Platform.runLater().
- All background tasks MUST use JavaFX Task<> (not raw Thread or Runnable).
- All public methods MUST have Javadoc comments.
- Every class MUST have a single responsibility.
- Use Spring annotations: @Service, @RestController, @Autowired, @Value.

## Architecture Rules
- Package structure: com.resumeanalyzer.{controller|service|model|util}
- No business logic in controllers. Controllers call services only.
- No file I/O anywhere except FileStorageService.
- No HTTP calls anywhere except GrokApiService.

## Storage Rules
- All analyses saved to: data/analyses/ directory
- File naming: analysis_{System.currentTimeMillis()}.json
- Use Gson for all serialization/deserialization
- FileStorageService is the ONLY class that reads or writes files

## Error Handling Rules
- All exceptions must be caught and shown to user with a friendly message.
- Never let a NullPointerException propagate to the user.
- All failed analyses must be saved to file storage with status="FAILED".
- If the data directory doesn't exist, create it — never crash on missing dir.

## What NOT to Do
- Do NOT add any database dependency to pom.xml.
- Do NOT use @Document, @Id, @Entity, or any ORM annotation.
- Do NOT create a web frontend (no React, Angular, HTML pages).
- Do NOT use Spring Security.
- Do NOT add Docker or Kubernetes configuration.
