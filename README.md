# AI Resume Analyzer

A powerful desktop application that evaluates your resume against industry standards using the Groq (Grok) AI. Receive a detailed ATS score, skill analysis, and actionable feedback to land your next job.

## Features
- **ATS Score**: Get a score from 0-100 based on keywords and formatting.
- **Skill Gap Analysis**: See exactly what keywords you are missing for your target role.
- **Resume Rewriting**: AI-powered rewriting of your weak sections.
- **Cover Letter Generation**: Create tailored cover letters based on your resume and target job.
- **Local History**: All analyses are saved locally as JSON files. No database required.

## Tech Stack
| Component | Technology |
|---|---|
| Language | Java 17+ |
| Backend | Spring Boot 3.2 |
| GUI | JavaFX 21 |
| AI Service | Groq API (Llama models) |
| PDF Parsing | Apache PDFBox |
| Storage | Local JSON File System |

## Prerequisites
- **JDK 17** or higher
- **Maven 3.8+**
- **Groq API Key**: Get one at [console.groq.com](https://console.groq.com)

## Setup & Run

1. **Clone the repository**:
   ```bash
   git clone https://github.com/PositiveMatician/AI-Resume-Analyser.git
   cd resume-analyzer
   ```

2. **Configure API Key**:
   Open `src/main/resources/application.properties` and add your Groq key:
   ```properties
   grok.api.key=YOUR_GROQ_API_KEY
   ```
   *Note: Never commit your API key to a public repository.*

3. **Build the project**:
   ```bash
   mvn clean install
   ```

4. **Run the application**:
   ```bash
   mvn spring-boot:run
   ```

## Data Storage
Your analysis history is stored in the `data/analyses/` folder within the project root. To clear your history, simply delete the JSON files in that directory.

## Sample Data
Check the `sample-resumes/` directory for test resumes to see the analyzer in action!
