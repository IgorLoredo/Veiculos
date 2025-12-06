## Desafio Tinnova - API de Veículos

API REST em Spring Boot para gestão de veículos com autenticação JWT, conversão de preço para USD com cache em Redis, filtros, paginação e documentação via Swagger.

### Como executar localmente
- Requisitos: Java 21+, Maven Wrapper (já incluso). Redis é opcional para cache de cotação (se ausente, a aplicação segue usando cache em memória).
- Subir a API: `./mvnw spring-boot:run`
- Endereços úteis:
  - Swagger/OpenAPI: `http://localhost:8080/swagger-ui.html`
  - H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:veiculos`, usuário `sa`, senha vazia)

### Executando com Docker
1) Gerar imagem:
```
docker build -t veiculos-api .
```
2) Rodar container (assumindo Redis externo opcional; sem Redis usa cache em memória):
```
docker run -p 8080:8080 \
  -e SPRING_REDIS_HOST=localhost \ 
  veiculos-api
```
Use `SPRING_REDIS_HOST`/`SPRING_REDIS_PORT` se tiver um Redis acessível; caso contrário, remova a linha do Redis.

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

### Exemplos rápidos com curl
Autenticação e export do token:
```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | jq -r .token)
```

Criar veículo (ADMIN):
```bash
curl -X POST http://localhost:8080/veiculos \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "modelo":"Pulse",
    "marca":"Fiat",
    "ano":2024,
    "cor":"Vermelha",
    "descricao":"SUV compacto",
    "placa":"ABC1D23",
    "precoBrl":120000
  }'
```

Listar com filtros (USER/ADMIN):
```bash
curl -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/veiculos?marca=Fiat&cor=Vermelha&minPreco=50000&maxPreco=150000"
```

Detalhe de veículo:
```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/veiculos/1
```

Relatório por marca:
```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/veiculos/relatorios/por-marca
```
