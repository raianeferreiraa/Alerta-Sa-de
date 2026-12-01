# Alerta Saúde — Backend

API REST para notificação de ocorrências de saúde pública, usada por Agentes Comunitários de Saúde (ACS) e pela Vigilância Sanitária.

**Stack:** Java 17 · Spring Boot 3.3 · Spring MVC · Spring Data JPA · Spring Security · Bean Validation · H2 (dev)

## Estrutura

```
src/main/java/com/alertasaude
├── AlertaSaudeApplication.java
├── config        SecurityConfig, RestSecurityHandlers (401/403 em JSON), DataInitializer (dados dev)
├── controller    OcorrenciaController, CategoriaController, UsuarioController
├── service       OcorrenciaService, CategoriaService, UsuarioService, UsuarioDetailsService
├── repository    UsuarioRepository, OcorrenciaRepository, CategoriaRepository
├── model         Usuario, Perfil, Ocorrencia, StatusOcorrencia, Prioridade, Categoria, Foto
├── dto           OcorrenciaRequest/Response, CategoriaResponse, UsuarioRequest/Response, PaginaResponse, ApiError
└── exception     GlobalExceptionHandler, RecursoNaoEncontradoException, RegraNegocioException

```

## Front-end

Interface web em HTML/CSS/JavaScript puro (sem build, sem dependências), servida pelo próprio Spring Boot a partir de `src/main/resources/static`:

```
static/index.html      telas: login, registrar ocorrência (ACS), painel (Vigilância/Admin), cadastro de ACS
static/css/style.css   estilos (tema claro/escuro automático, responsivo)
static/js/app.js       lógica: login, chamadas à API, permissões na interface

```

Depois de `mvn spring-boot:run`, abra **http://localhost:8080** e entre com um dos usuários abaixo.
O que cada perfil faz e vê:

* **ACS:** registra ocorrências, acompanha as suas e edita ocorrências próprias que ainda não foram atualizadas pela Vigilância.

* **Vigilância:** filtra o painel, atualiza/resolve ocorrências e cadastra novos ACS.

* **Admin:** consulta o painel e cadastra novos ACS.

Novo endpoint de apoio: `GET /api/me` devolve nome e perfis do usuário logado (usado no login).

## Executar

```
mvn spring-boot:run

```

A aplicação sobe em `http://localhost:8080`. Com o perfil `dev` são criados estes usuários (apenas para desenvolvimento):

| Perfil | E-mail | Senha | 
| ----- | ----- | ----- | 
| `ROLE_ACS` | acs@alertasaude.com | `acs123` | 
| `ROLE_VIGILANCIA` | vigilancia@alertasaude.com | `vigilancia123` | 
| `ROLE_ADMIN` | admin@alertasaude.com | `admin123` | 

## Permissões

| Endpoint | ACS | Vigilância | Admin | 
| ----- | ----- | ----- | ----- | 
| `POST /api/ocorrencias` | ✔ |  |  | 
| `GET /api/ocorrencias/minhas` | ✔ |  |  | 
| `PUT / PATCH /api/ocorrencias/{id}`\* | ✔ |  |  | 
| `GET /api/ocorrencias` |  | ✔ | ✔ | 
| `PATCH /api/ocorrencias/{id}/resolver` |  | ✔ |  | 
| `GET /api/categorias` | ✔ | ✔ | ✔ | 
| `POST /api/usuarios/acs` (ou `/api/acs`) |  | ✔ | ✔ | 

*\*Permitido apenas para o ACS autor da ocorrência e enquanto ela ainda não tiver sido atualizada pela Vigilância.*

*Ajuste o caminho exato caso tenha nomeado a rota de cadastro de ACS de outra forma no controller.*

## Exemplos

```
# 1) Categorias disponíveis
curl -u acs@alertasaude.com:acs123 http://localhost:8080/api/categorias

# 2) ACS registra uma ocorrência
curl -u acs@alertasaude.com:acs123 -X POST http://localhost:8080/api/ocorrencias \
  -H "Content-Type: application/json" \
  -d '{
        "descricao": "Pneus com água parada no quintal",
        "endereco": "Rua das Flores, 120",
        "latitude": -11.8,
        "longitude": -40.1,
        "prioridade": "ALTA",
        "categoriaId": 1,
        "fotos": ["https://exemplo.com/fotos/pneus.jpg"]
      }'

# 3) ACS edita ocorrência própria antes da atualização da Vigilância
curl -u acs@alertasaude.com:acs123 -X PUT http://localhost:8080/api/ocorrencias/1 \
  -H "Content-Type: application/json" \
  -d '{
        "descricao": "Pneus com água parada no quintal e terreno vizinho",
        "endereco": "Rua das Flores, 120",
        "latitude": -11.8,
        "longitude": -40.1,
        "prioridade": "ALTA",
        "categoriaId": 1,
        "fotos": ["https://exemplo.com/fotos/pneus.jpg"]
      }'

# 4) Vigilância lista (filtros e paginação opcionais)
curl -u vigilancia@alertasaude.com:vigilancia123 \
  "http://localhost:8080/api/ocorrencias?status=PENDENTE&prioridade=ALTA&page=0&size=10"

# 5) Vigilância resolve
curl -u vigilancia@alertasaude.com:vigilancia123 -X PATCH \
  http://localhost:8080/api/ocorrencias/1/resolver

# 6) Vigilância ou Admin cadastra novo ACS
curl -u vigilancia@alertasaude.com:vigilancia123 -X POST http://localhost:8080/api/usuarios/acs \
  -H "Content-Type: application/json" \
  -d '{
        "nome": "Novo ACS",
        "email": "novo.acs@alertasaude.com",
        "senha": "senhaSegura123"
      }'

```

## Formato de erro (todos os endpoints)

```
{
  "timestamp": "2026-11-10T17:30:00",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Dados inválidos. Verifique os campos informados.",
  "caminho": "/api/ocorrencias",
  "campos": [{ "campo": "descricao", "mensagem": "A descrição é obrigatória" }]
}

```

| Situação | Status | 
| ----- | ----- | 
| Validação, JSON inválido, enum/parâmetro inválido | 400 | 
| Sem login / credenciais inválidas | 401 | 
| Perfil sem permissão ou tentativa de editar ocorrência de outro ACS | 403 | 
| Ocorrência/categoria inexistente | 404 | 
| Ocorrência já atualizada/resolvida pela Vigilância, conflito/duplicidade | 409 | 
| Erro inesperado (detalhe só no log) | 500 | 

## 