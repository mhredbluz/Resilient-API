# API Resiliente com Spring Boot e Resilience4j

Projeto para demonstrar integracao com um servico externo instavel e aplicar resiliencia de forma profissional com Spring Boot.

## Problema

Em integracoes reais, um servico externo pode:

- responder normalmente
- demorar alem do aceitavel
- retornar erro temporario

Se a API consumidora nao tratar isso corretamente, o sistema fica lento, instavel e propaga falhas para o cliente final.

## Solucao

Este projeto separa o fluxo em dois servicos:

- `main-api`: API principal que expoe `GET /consulta-cliente`
- `external-service-fake`: servico externo fake que simula sucesso, lentidao e falha

A API principal aplica resiliencia com `Resilience4j`:

- `Retry`: tenta novamente quando a chamada falha
- `Circuit Breaker`: interrompe chamadas quando a dependencia externa esta ruim
- `TimeLimiter`: evita ficar preso esperando indefinidamente
- `Fallback`: devolve resposta controlada quando o servico externo esta indisponivel

## Tecnologias usadas

- Java 21
- Spring Boot 3.3.5
- Maven
- Resilience4j
- Docker
- Docker Compose

## Estrutura

```text
.
|-- pom.xml
|-- docker-compose.yml
|-- README.md
|-- main-api
|   |-- Dockerfile
|   `-- src/main/java/com/resilientapi/mainapi
`-- external-service-fake
    |-- Dockerfile
    `-- src/main/java/com/resilientapi/externalfake
```

## Endpoints

### API principal

`GET /consulta-cliente?documento=12345678900`

Parametro opcional para demonstracao:

`cenario=SUCCESS|SLOW|ERROR`

Exemplos:

```bash
curl "http://localhost:8080/consulta-cliente?documento=12345678900&cenario=SUCCESS"
curl "http://localhost:8080/consulta-cliente?documento=12345678900&cenario=SLOW"
curl "http://localhost:8080/consulta-cliente?documento=12345678900&cenario=ERROR"
```

### Servico externo fake

`GET /clientes/{documento}`

Parametro opcional:

`cenario=SUCCESS|SLOW|ERROR`

Sem `cenario`, o comportamento eh aleatorio:

- `60%` sucesso
- `25%` lentidao
- `15%` erro

## Como executar com Docker Compose

Pre-requisito: Docker Desktop ou Docker Engine com `docker compose`.

```bash
docker compose up --build
```

Ao subir:

- `main-api` fica em `http://localhost:8080`
- `external-service-fake` fica em `http://localhost:8081`

Para derrubar:

```bash
docker compose down
```

## Como executar sem Docker

### 1. Suba o servico fake

```bash
mvn -pl external-service-fake spring-boot:run
```

### 2. Em outro terminal, suba a API principal

```bash
mvn -pl main-api spring-boot:run
```

## Comportamentos esperados

### Sucesso

```json
{
  "documento": "12345678900",
  "nome": "Cliente 12345678900",
  "status": "ATIVO",
  "origemCenario": "SUCCESS",
  "mensagem": "Consulta realizada com sucesso"
}
```

### Timeout com fallback

Quando o servico fake demora mais do que o limite configurado:

```json
{
  "documento": "12345678900",
  "nome": "Cliente indisponivel",
  "status": "INDISPONIVEL",
  "origemCenario": "FALLBACK_SLOW",
  "mensagem": "Servico externo indisponivel: tempo limite excedido"
}
```

### Erro com fallback

```json
{
  "documento": "12345678900",
  "nome": "Cliente indisponivel",
  "status": "INDISPONIVEL",
  "origemCenario": "FALLBACK_ERROR",
  "mensagem": "Servico externo indisponivel no momento"
}
```

### Erro de requisicao invalida

```json
{
  "timestamp": "2026-04-19T15:50:52.0403137-03:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Parametro obrigatorio ausente: documento",
  "path": "/consulta-cliente"
}
```

## Configuracao de resiliencia

Configurada em `main-api/src/main/resources/application.properties`:

- `Retry`: 3 tentativas
- `TimeLimiter`: timeout de 2 segundos
- `Circuit Breaker`:
  - janela de 6 chamadas
  - minimo de 4 chamadas para avaliar
  - abre com taxa de falha maior ou igual a 50%
  - fica aberto por 10 segundos

## Logs

O projeto registra:

- tentativas de retry
- transicoes do circuit breaker
- timeouts
- fallback acionado
- tempo de resposta por requisicao
- simulacao de lentidao e erro no servico fake

## Fluxo da demonstracao

### 1. Cenário normal

Chame:

```bash
curl "http://localhost:8080/consulta-cliente?documento=12345678900&cenario=SUCCESS"
```

### 2. Timeout

Chame:

```bash
curl "http://localhost:8080/consulta-cliente?documento=12345678900&cenario=SLOW"
```

Resultado esperado:

- `TimeLimiter` interrompe a espera
- `Retry` tenta novamente
- fallback responde de forma controlada

### 3. Falha externa

Chame varias vezes:

```bash
curl "http://localhost:8080/consulta-cliente?documento=12345678900&cenario=ERROR"
```

Resultado esperado:

- falhas sao contabilizadas
- `Retry` reexecuta
- `Circuit Breaker` pode abrir se a taxa de falha ultrapassar o limite
- novas chamadas podem ser bloqueadas temporariamente

## Limitacoes atuais

- sem persistencia em banco
- sem testes automatizados
- sem observabilidade com metricas/exportacao

## Proximos passos

- adicionar testes automatizados dos cenarios de resiliencia
- incluir Actuator e metricas
- versionar imagens Docker
- melhorar readiness/healthcheck no compose
