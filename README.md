# UASAMS Report Engine (SFWE 301, Team 6)

Java 17 Swing app that filters, sorts, shows and exports scholarship applications from `data/test.csv`.

- **Build:** `mvn -q compile`
- **Test:** `mvn test` (JUnit 5 tests in `src/test/java/uasams/reports/ReportEngineTest.java`)
- **Run:** `mvn -q compile exec:java` (run from this folder so `data/test.csv` is found)
- **No `mvn` on PATH?** Use IntelliJ's copy: `C:\Program Files\JetBrains\IntelliJ IDEA <version>\plugins\maven-plugin\lib\maven3\bin\mvn.cmd`
- Requirement code is tagged with `// REQ 8.5.x` comments for the requirement-to-test mapping.
