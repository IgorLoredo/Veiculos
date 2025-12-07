## Veículos API

Aplicação REST em Spring Boot para gestão de veículos com autenticação JWT, conversão de preço USD/BRL (cache Redis/local), filtros avançados e documentação OpenAPI.

### Visão geral
- **Stack**: Java 21, Spring Boot 3.3, Spring Security, Spring Data JPA (H2), Redis (opcional), MapStruct, Lombok, Jacoco.
- **Domínio e casos de uso** seguem **arquitetura hexagonal**: domínio/portas isoladas, adaptadores explícitos, conversão de moeda feita no caso de uso.
- **Segurança**: JWT com roles `USER` (GET) e `ADMIN` (CRUD). Login em `/auth/login`.
- **Dados**: H2 em memória por padrão; preços armazenados em USD para consistência; filtros aceitam valores em BRL na borda e são convertidos internamente.

### Organização dos módulos
- `core/domain`: entidade `Vehicle` e exceções de domínio.
- `core/ports`: contratos de entrada (`VehicleUseCase`, `AuthUseCase` etc.) e saída (`VehicleRepositoryPort`, `CurrencyPort`).
- `application`: commands/queries/view models e serviços de caso de uso (`application/service/VehicleService`).
- `infrastructure/adapters/input/web`: REST controllers, DTOs e mappers; segurança (JWT).
- `infrastructure/adapters/output/persistence/jpa`: Spring Data JPA, specifications e adapter do repositório.
- `infrastructure/adapters/output/external`: cliente de câmbio com cache (Redis/local).
- `infrastructure/config`: beans de infraestrutura (RestTemplate, Security, OpenAPI etc.).

### Endpoints principais
- `POST /auth/login` — retorna JWT.
- `GET /veiculos` — paginação, ordenação e filtros (`marca`, `ano`, `cor`, `minPreco`, `maxPreco`, `ativo`).
- `GET /veiculos/{id}` — detalhe.
- `GET /veiculos/relatorios/por-marca` — agregação por marca.
- `POST|PUT|PATCH|DELETE /veiculos` — operações administrativas (role `ADMIN`).

### Execução local
- Pré-requisitos: Java 21+, Maven Wrapper incluso. Redis é opcional (se ausente, usa cache local).
- Subir a API: `./mvnw spring-boot:run`
- URLs úteis:
  - Swagger UI: `http://localhost:8080/swagger-ui.html`
  - H2 Console: `http://localhost:8080/h2-console` (JDBC `jdbc:h2:mem:veiculos`, user `sa`, senha vazia)

### Docker
```bash
docker build -t veiculos-api .
docker run -p 8080:8080 \
  -e SPRING_REDIS_HOST=localhost \
  veiculos-api
```
Remova a variável de Redis se não houver instância disponível.

### Testes e qualidade
- Executar testes: `./mvnw test`
- Cobertura Jacoco gerada em `target/site/jacoco/index.html`.
- Testes abrangem controllers, casos de uso, adapters JPA, segurança (JWT) e serviço de câmbio com cache/fallback.

### Decisões chave
- **Hexagonal**: controllers só conhecem DTOs REST; casos de uso conversam via ports e view models; adapters de saída convertem para persistência/HTTP.
- **Moeda**: preços persistidos em USD; filtros em BRL convertidos no caso de uso antes de atingir o repositório.
- **Cache de câmbio**: Redis com TTL configurável (`currency.cache.ttl-minutes`, padrão 30); fallback para cache local se Redis indisponível.

### Credenciais de exemplo
- ADMIN: `admin / admin123`
- USER: `user / user123`
