## Desafio Tinnova - API de Veículos

API REST em Spring Boot para gestão de veículos com autenticação JWT, conversão de preço para USD com cache em Redis, filtros, paginação e documentação via Swagger.

### Como executar
- Requisitos: Java 21+, Maven, (opcional) Redis local em `localhost:6379` para cache da cotação.
- Subir aplicação: `./mvnw spring-boot:run`
- Swagger/OpenAPI: `http://localhost:8080/swagger-ui.html`
- H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:veiculos`)

### Autenticação
- Login: `POST /auth/login` com JSON `{"username":"admin","password":"admin123"}` ou `{"username":"user","password":"user123"}`
- Use o token retornado no header `Authorization: Bearer <token>`.
- Perfis: USER (somente GETs), ADMIN (GET/POST/PUT/PATCH/DELETE).

### Principais endpoints
- `GET /veiculos` — paginação, ordenação e filtros por `marca`, `ano`, `cor`, `minPreco`, `maxPreco` (valores em BRL convertidos para USD).
- `GET /veiculos/{id}` — detalhe.
- `GET /veiculos/relatorios/por-marca` — contagem agrupada por marca.
- `POST /veiculos` — cria veículo (ADMIN).
- `PUT /veiculos/{id}` — atualização completa (ADMIN).
- `PATCH /veiculos/{id}` — atualização parcial (ADMIN).
- `DELETE /veiculos/{id}` — soft delete (`ativo=false`, ADMIN).

### Conversão de preço
- Requests recebem `precoBrl` e são armazenados em USD.
- A cotação é buscada em `https://economia.awesomeapi.com.br/json/last/USD-BRL` com fallback em `https://api.frankfurter.app/latest?from=USD&to=BRL`.
- Valor da cotação cacheado no Redis com TTL configurável (`currency.cache.ttl-minutes`, padrão 30). Falhas de Redis usam cache em memória.

### Testes
- Executar: `./mvnw test`
- Cobertura inclui serviços (placa duplicada, filtros, patch inválido), controllers (401/403/409 e payload de erro), repositório (filtros e constraint de placa) e integração completa (login → criar → listar/filtrar → detalhar → relatório).

### Credenciais de exemplo
- ADMIN: `admin / admin123`
- USER: `user / user123`
