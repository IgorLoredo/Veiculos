## Desafio Tinnova - API de Veiculos

API REST em Spring Boot para gestao de veiculos com autenticacao JWT, conversao de preco para USD com cache em Redis, filtros, paginacao e documentacao via Swagger.

### Arquitetura (Hexagonal)
- Dominio (`core/domain`): entidades e regras de negocio.
- Portas (`core/ports`): entrada/saida para casos de uso e integracoes.
- Aplicacao (`application`): commands/queries/view models e orquestracao de casos de uso (`application/service/VehicleService` implementa `VehicleUseCase`/`VehicleReportUseCase`).
- Adaptador de entrada: REST em `infrastructure/adapters/input/web/rest` (DTOs + `VehicleApiMapper`) traduz HTTP -> commands/views.
- Adaptadores de saida: `infrastructure/adapters/output/persistence/jpa` (JPA + Specifications) implementa `VehicleRepositoryPort`; `infrastructure/adapters/output/external/CurrencyService` implementa `CurrencyPort` usando RestTemplate + Redis/local cache.
- Filtros de preco chegam em BRL na borda e sao convertidos para USD dentro do caso de uso antes de atingir o repositorio.

### Como executar localmente
- Requisitos: Java 21+, Maven Wrapper (mvnw) incluso. Redis e opcional para cache de cotacao (sem Redis o cache cai para memoria local).
- Subir a API: `./mvnw spring-boot:run`
- Enderecos uteis:
  - Swagger/OpenAPI: `http://localhost:8080/swagger-ui.html`
  - H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:veiculos`, usuario `sa`, senha vazia)

### Executando com Docker
1) Gerar imagem:
```
docker build -t veiculos-api .
```
2) Rodar container (Redis opcional):
```
docker run -p 8080:8080 \
  -e SPRING_REDIS_HOST=localhost \
  veiculos-api
```
Configure `SPRING_REDIS_HOST`/`SPRING_REDIS_PORT` se tiver um Redis acessivel; caso contrario, remova a variavel.

### Autenticacao
- Login: `POST /auth/login` com JSON `{"username":"admin","password":"admin123"}` ou `{"username":"user","password":"user123"}`.
- Use o token retornado no header `Authorization: Bearer <token>`.
- Perfis: USER (somente GETs), ADMIN (GET/POST/PUT/PATCH/DELETE).

### Principais endpoints
- `GET /veiculos` — paginacao, ordenacao e filtros por `marca`, `ano`, `cor`, `minPreco`, `maxPreco` (valores em BRL, convertidos internamente para USD).
- `GET /veiculos/{id}` — detalhe.
- `GET /veiculos/relatorios/por-marca` — contagem agrupada por marca.
- `POST /veiculos` — cria veiculo (ADMIN).
- `PUT /veiculos/{id}` — atualizacao completa (ADMIN).
- `PATCH /veiculos/{id}` — atualizacao parcial (ADMIN).
- `DELETE /veiculos/{id}` — soft delete (`ativo=false`, ADMIN).

### Conversao de preco
- Requests recebem `precoBrl` e sao armazenados em USD.
- Cotacao buscada em `https://economia.awesomeapi.com.br/json/last/USD-BRL` com fallback em `https://api.frankfurter.app/latest?from=USD&to=BRL`.
- Valor da cotacao cacheado no Redis com TTL configuravel (`currency.cache.ttl-minutes`, padrao 30). Falhas de Redis usam cache em memoria.

### Testes
- Executar: `./mvnw test`
- Cobertura inclui servicos (placa duplicada, filtros, patch invalido), controllers (401/403/409 e payload de erro), repositorio (filtros e constraint de placa) e integracao completa (login -> criar -> listar/filtrar -> detalhar -> relatorio).

### Credenciais de exemplo
- ADMIN: `admin / admin123`
- USER: `user / user123`

### Exemplos rapidos com curl
Autenticacao e export do token:
```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | jq -r .token)
```

Criar veiculo (ADMIN):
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

Detalhe de veiculo:
```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/veiculos/1
```

Relatorio por marca:
```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/veiculos/relatorios/por-marca
```
