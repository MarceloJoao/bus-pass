# Documentação da API

**Base URL:** `http://localhost:8080`

---

## Usuários (`/users`)

### 1. Criar Usuário

* **Método:** `POST`
* **URL:** `/users`
* **Body (JSON):**
```json
{
  "name": "João Silva",
  "email": "joao@email.com",
  "phone": "84911111111"
}

```


### 2. Listar todos

* **Método:** `GET`
* **URL:** `/users`

### 3. Buscar por ID

* **Método:** `GET`
* **URL:** `/users/{id}`
* **Exemplo:** `/users/1`

### 4. Atualizar Telefone

* **Método:** `PATCH`
* **URL:** `/users/{id}/phone`
* **Body (JSON):**
```json
{
  "phone": "84911111111"
}
```

---

## Viagens (`/trips`)

### 1. Cadastrar Viagem

* **Método:** `POST`
* **URL:** `/trips`
* **Body (JSON):**
* *Formatos de data: ISO8601 (AAAA-MM-DDTHH:mm:ss)*
* *Tipos: `EMPRESA` ou `PREFEITURA`*

```json
{
  "origin": "São Paulo",
  "destination": "Rio de Janeiro",
  "departureTime": "2027-12-25T08:00:00",
  "type": "EMPRESA",
  "availableSeats": 40,
  "details": "Parada do viaduto, chegar com pelo menos 20 minutos de antecedência"
}
```

### 2. Atualizar Viagem

* **Método:** `PUT`
* **URL:** `/trips/{id}`
* **Body (JSON):** mesmos campos do cadastro (`availableSeats` aceita `0` para viagens lotadas).

### 3. Listar Viagens

* **Método:** `GET`
* **URL:** `/trips` (aceita filtro opcional `?type=PREFEITURA` ou `?type=EMPRESA`)

### 4. Buscar Viagem por ID

* **Método:** `GET`
* **URL:** `/trips/{id}`

### 5. Remover Viagem

* **Método:** `DELETE`
* **URL:** `/trips/{id}`

---

## Passagens (`/tickets`)

### 1. Comprar Passagem

* **Método:** `POST`
* **URL:** `/tickets`
* **Body (JSON):**

```json
{
  "userId": 1,
  "tripId": 5,
  "seatNumber": 12
}
```

> Valida existência do usuário e viagem, bloqueia reservas para viagens do tipo `PREFEITURA` (que utilizam carteirinha digital), verifica se a viagem ainda não partiu, se o assento é `>= 1`, se há assentos disponíveis (`availableSeats > 0`) e se o assento ainda não está ocupado. Ao confirmar, decrementa `availableSeats` automaticamente.

### 2. Listar Passagens Vendidas

* **Método:** `GET`
* **URL:** `/tickets`

---

## Documentos (`/documents`)

### 1. Enviar Documento (Upload Multipart)

* **Método:** `POST`
* **URL:** `/documents/user/{userId}/upload`
* **Content-Type:** `multipart/form-data`
* **Campos:**
  * `file`: PDF, JPG ou PNG (máx. 5 MB)
  * `type`: `RG`, `COMPROVANTE_RESIDENCIA`, `DECLARACAO_DA_INSTITUICAO` ou `OUTROS` (também aceita rótulos em português como `"RG ou CPF"`)

### 2. Enviar Documento via JSON (Compatibilidade)

* **Método:** `POST`
* **URL:** `/documents/user/{userId}`
* **Body (JSON):**
```json
{
  "fileName": "comprovante_residencia.pdf",
  "filePath": "http://localhost:8080/documents/files/arquivo.pdf",
  "type": "COMPROVANTE_RESIDENCIA"
}
```

### 3. Listar Documentos de um Usuário

* **Método:** `GET`
* **URL:** `/documents/user/{userId}`

### 4. Buscar Documento por ID

* **Método:** `GET`
* **URL:** `/documents/{id}`

### 5. Baixar/Visualizar Arquivo Armazenado

* **Método:** `GET`
* **URL:** `/documents/files/{storedFileName}`

### 6. Reenviar / Atualizar Documento (Upload Multipart)

* **Método:** `PUT`
* **URL:** `/documents/{id}`
* **Content-Type:** `multipart/form-data`
* **Campos:** `file` e `type` (status retorna automaticamente para `PENDENTE`)

### 7. Aprovar Documento

* **Método:** `PUT`
* **URL:** `/documents/{id}/approve`

### 8. Rejeitar Documento

* **Método:** `PUT`
* **URL:** `/documents/{id}/reject`
* **Body (JSON, opcional):**
```json
{
  "rejectionReason": "Documento ilegível"
}
```

> Os três documentos obrigatórios (`RG`, `COMPROVANTE_RESIDENCIA` e `DECLARACAO_DA_INSTITUICAO`) devem estar com status `APROVADO` (além do perfil estudantil preenchido) para emissão automática da carteirinha digital; a categoria `OUTROS` é opcional. Reenviar um documento limpa `rejectionReason` e `reviewedAt` e retorna o status para `PENDENTE`.

---

## Perfil Estudantil (`/students`)

### 1. Criar ou Atualizar Perfil Estudantil

* **Método:** `PUT`
* **URL:** `/students/{userId}/profile`
* **Body (JSON):**
```json
{
  "instituteName": "IFRN Campus Central",
  "courseName": "Técnico em Informática",
  "shift": "MATUTINO"
}
```

### 2. Buscar Perfil Estudantil

* **Método:** `GET`
* **URL:** `/students/{userId}/profile`

---

## Carteirinha Digital (`/credentials`)

### 1. Consultar Status / Requisitos da Carteirinha

* **Método:** `GET`
* **URL:** `/credentials/user/{userId}`

### 2. Validar QR Code (Motorista / Embarque)

* **Método:** `GET`
* **URL:** `/credentials/verify/{token}`

### 3. Revogar Carteirinha (Admin)

* **Método:** `PUT`
* **URL:** `/credentials/user/{userId}/revoke`
* **Body (JSON, opcional):** `{ "revocationReason": "Motivo" }`

### 4. Renovar / Reemitir Carteirinha (Admin)

* **Método:** `PUT`
* **URL:** `/credentials/user/{userId}/renew`
* **Body (JSON, opcional):** `{ "validUntil": "2027-06-30T23:59:59" }`

---

## Relatórios Municipais (`/admin/reports`)

* `GET /admin/reports/overview` — Visão geral consolidada (estudantes com perfil, agrupamentos, documentos e carteirinhas)
* `GET /admin/reports/students/by-institute` — Quantidade de estudantes por `instituteName`
* `GET /admin/reports/students/by-shift` — Quantidade de estudantes por `shift`
* `GET /admin/reports/students/by-institute-and-shift` — Quebra por `(instituteName, shift)`
* `GET /admin/reports/documents/summary` — Resumo de status dos documentos (`PENDENTE`, `APROVADO`, `REJEITADO`)
* `GET /admin/reports/credentials/summary` — Resumo de carteirinhas (`ATIVA`, `REVOGADA`, `EXPIRADA`)

---

## Enums Disponíveis

### TipoViagem

* `EMPRESA`
* `PREFEITURA`

### StatusDocumento

* `PENDENTE`
* `APROVADO`
* `REJEITADO`

### TipoDocumento

* `RG`
* `COMPROVANTE_RESIDENCIA`
* `DECLARACAO_DA_INSTITUICAO`
* `OUTROS`

### StudyShift (Turno de Estudo)

* `MATUTINO`
* `VESPERTINO`
* `NOTURNO`

### CredentialStatus (Status da Carteirinha)

* `ATIVA`
* `REVOGADA`
* `EXPIRADA`

### StorageProvider

* `LOCAL`
* `EXTERNAL_URL`
* `GOOGLE_DRIVE`

---

## Teste Local Inicial (Fluxo Prefeitura)

Passo a passo para preparar um usuário base via terminal e validar o ciclo completo (perfil estudantil, envio local de documentos, aprovação e carteirinha digital) com a API rodando em `http://localhost:8080`.

### 1. Verificar usuários cadastrados

Confirme se já existe algum usuário criado no banco (por exemplo, após recriar os containers com `docker compose down -v`):

```bash
curl -i http://localhost:8080/users
```

Resultado esperado: 200 OK com a lista de usuários em JSON ([] caso o banco esteja vazio).

### 2. Criar usuário inicial de teste

Caso a lista esteja vazia (ou não exista o id esperado pelo frontend), crie um usuário diretamente pela API:

```bash
curl -i -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"name":"João Silva","email":"joao@email.com","phone":"84911111111"}'
```

Resultado esperado: 201 Created retornando o usuário criado e o id gerado pelo PostgreSQL (use esse id nos próximos passos).

### 3. Subir o backend em `bus-pass`

```bash
docker compose up ##--build se for a primeira vez
```

### 4. Subir o frontend em `bus-pass-front`

```bash
npm run dev
```

### 5. Validar o fluxo completo no frontend (mesma sessão)

 1. Perfil estudantil: salve instituteName, courseName e shift (MATUTINO, VESPERTINO ou NOTURNO) para o userId criado (PUT /students/{userId}/profile).
 2. Envio local de documentos: anexe via FormData os 3 documentos obrigatórios (RG, COMPROVANTE_RESIDENCIA e DECLARACAO_DA_INSTITUICAO em PDF, JPG ou PNG de até 5 MB) em POST /documents/user/{userId}/upload e confirme a gravação na pasta local uploads/documents.
 3. Revisão administrativa: liste os envios pendentes (GET /documents/pending), abra o arquivo salvo localmente (GET /documents/files/{storedFileName}) e aprove os 3 documentos (PUT /documents/{id}/approve).
 4. Carteirinha digital e verificação: consulte GET /credentials/user/{userId} para confirmar a emissão automática da carteirinha com status ATIVA e valide o qrCodeToken em GET /credentials/verify/{token}.
