# Java backend interview preparation

## Two resume bullets (adapt to the role)

- Developed a Java 17/Spring Boot environmental issue tracker with PostgreSQL, validated REST APIs, JWT/BCrypt authentication, role-based authorization, pagination, status history and notifications.
- Integrated Spring AI and local Ollama models for human-reviewed issue classification and embedding-based similarity search; verified backend workflows with 40 automated tests and GitHub Actions, plus Dockerized builds.

Use the AI bullet only if you can demonstrate the local feature and explain the implementation. The test count refers to the verified CI run on commit 783391c; don't imply 40 AI tests or claim code coverage without a coverage report.

## Be ready to explain

| Question | What this project actually does |
|---|---|
| Why separate controller, service and repository? | Validates request DTOs, keeps business rules in services, and isolates queries in the repository. |
| JWT versus sessions? | Bearer JWTs are signed and checked for expiration; current user authorities are loaded from the database. BCrypt hashes passwords. |
| Why Flyway and ddl-auto=validate? | Versioned migrations control schema changes; validation checks that the JPA entities match. |
| How is status integrity maintained? | Only authorized roles transition issues through the allowed workflow, with transactional audit history and notifications, plus optimistic locking. |
| How are images validated? | Decode and validate actual PNG/JPEG content, limit request size and pixels, generate file names, and store re-encoded images. |
| Why Spring AI and Ollama? | Spring AI offers Java model abstraction; Ollama runs the models locally. Qwen provides JSON suggestions; Nomic produces text embeddings. |
| How do you detect similar issues? | Embed the new report and a bounded batch of recent reports with appropriate task prefixes, compute cosine similarity in Java, filter by a heuristic 0.72, and return the top three. |
| What if the model fails? | Return a controlled error; the normal form and CRUD workflow remain available. Users review suggestions before applying. |
| What about scalability? | Current similarity is on-demand over 12 reports, not a vector index. Persistent embeddings, evaluated thresholds, location checks and rate limiting are future improvements. |
| How do you test it? | JUnit/Mockito/MockMvc tests, actual PostgreSQL in CI, simulated Ollama HTTP contract, and separate manual real-model checks. |

## What not to claim

Do not claim production-scale usage, reduced resolution times, RAG, vector databases, fine-tuning, model accuracy, microservices, cloud AI deployment or test coverage percentages that have not been implemented or measured. This is a portfolio project, and the hosted version may have AI disabled. Explain what you built and what you would improve.
