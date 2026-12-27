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

---

## Viagens (`/trips`)

### 1. Cadastrar Viagem

* **Método:** `POST`
* **URL:** `/trips`
* **Body (JSON):**
* *Formatos de data: ISO8601 (AAAA-MM-DDTHH:mm:ss)*
* *Tipos: `EMPRESA` ou `PREFEITURA*`


```json
{
  "origin": "São Paulo",
  "destination": "Rio de Janeiro",
  "departureTime": "2024-12-25T08:00:00",
  "type": "EMPRESA",
  "details": "Parada do viaduto, chegar com pelo menos 20 minutos de antecedência"
}

```



### 2. Listar Viagens

* **Método:** `GET`
* **URL:** `/trips`

### 3. Buscar Viagem por ID

* **Método:** `GET`
* **URL:** `/trips/{id}`

---

## Passagens (`/tickets`)

### 1. Comprar Passagem

**Atenção:** Este endpoint usa **Query Parameters**, não JSON no corpo.

* **Método:** `POST`
* **URL:** `/tickets/buy?userId={userId}&tripId={tripId}&seatNumber={seat}`
* **Exemplo de chamada:**
`POST /tickets/buy?userId=1&tripId=5&seatNumber=12`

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