# SmartPOS - Fluxo de venda

App Android em Kotlin que simula o fluxo de venda de uma maquininha: o operador informa o valor e o tipo de pagamento (débito ou crédito à vista), o app envia a autorização, acompanha o resultado por polling e emite o comprovante.

## Como rodar

1. Abrir o projeto no Android Studio e deixar o Gradle sincronizar (precisa do Android SDK Platform 37 instalado).
2. Rodar o módulo `app` em um emulador ou aparelho (minSdk 24).
3. Por padrão o app usa o backend mockado. Para apontar para um backend real, ajustar `PosConfig` (`USE_MOCK = false` e `BASE_URL`, que precisa começar com `https://`).

## Estrutura

O projeto tem dois módulos:

- `network`: tudo que fala com o backend. Interface `PaymentAPI`, implementação HTTP, criptografia AES, modelos e o mock.
- `app`: telas, regra da venda e impressão.

```
network/
  model/    TransactionRequest, PollingResponse, enums
  http/     HttpPaymentApi
  crypto/   AesGcm
  mock/     MockPaymentApi

app/
  config/   PosConfig
  domain/   Sale, SaleProcessor, SaleRepository, Printer
  print/    ReceiptPrinter, ReceiptRenderer
  ui/       home, sale
```

Separei o `network` para que a regra de venda dependa só da interface `PaymentAPI`. Trocar o mock pelo HTTP é uma linha no `App.kt`, e o `SaleProcessor` pode ser testado sem rede.

O `SaleProcessor` executa uma venda (autoriza, consulta, desfaz, imprime). O `SaleRepository` guarda as vendas e decide onde elas rodam. A tela só observa o estado dele através do `SaleViewModel`.

## Fluxo de uma venda

1. A tela gera um `transactionId` (UUID) uma única vez por venda.
2. `POST /authorization` com o corpo criptografado. Só o status HTTP 200 importa.
3. Polling em `GET /polling?transactionId=` a cada 1 segundo até vir `APROVADA`, `REJEITADA` ou `DESFEITA`.
4. Se passar de 15 segundos no total (autorização mais polling), ou se houver qualquer erro de comunicação, o app chama `POST /undo` e a venda termina como desfeita.
5. Ao fim da venda, qualquer que seja o status (aprovada, rejeitada ou desfeita), o app imprime o comprovante e mostra um modal com ele. O comprovante traz data e hora, estabelecimento, terminal, `transactionId`, valor, tipo de pagamento e status.

O limite de 15 s cobre a transação inteira, não cada chamada. Os timeouts de conexão e leitura do HTTP são de 5 s, porque o timeout das coroutines não interrompe uma chamada bloqueada.

Se o `undo` falhar, ele tenta mais duas vezes. Se continuar falhando, a venda fica marcada como "falha ao desfazer", para não mostrar ao operador um estado que não é verdade.

## Decisões

**UI em XML com Activities.** O fluxo tem duas telas simples e formulário curto. XML com `findViewById` resolve sem dependência extra, é o que uso no dia a dia em apps de maquininha, e os aparelhos de POS costumam ser mais limitados, então um app enxuto ajuda. Compose seria uma boa escolha se o app crescesse em telas e estados.

**Idempotência.** O `transactionId` é criado uma vez e reaproveitado em qualquer nova tentativa da mesma venda. O mock usa `putIfAbsent`, então repetir a autorização não cria uma segunda transação.

**Valores em centavos.** O valor trafega como `Long` em centavos. A máscara do campo trabalha só com os dígitos digitados. Isso evita erro de arredondamento com decimal.

**A venda não pertence à tela.** As vendas rodam no `SaleRepository`, em um escopo da aplicação, e não no `ViewModel`. Antes, voltar da tela destruía o `ViewModel`, cancelava a coroutine e a venda era abandonada no meio. Agora voltar, girar ou bloquear a tela não interrompe nada. Se mesmo assim a coroutine for cancelada, o `SaleProcessor` envia o `undo` antes de sair, porque o backend pode já ter recebido a autorização.

**Resultado como estado.** O comprovante a mostrar fica como estado no repositório, e não como evento. Se a venda termina com a tela parada (aparelho bloqueado, app em segundo plano), o modal aparece quando a tela volta. Ele só sai da fila quando o operador o fecha. Enquanto há venda em processamento a tela fica ligada, para o aparelho não apagar no meio da transação.

**Vendas em paralelo.** Cada venda roda em sua própria coroutine e o estado é atualizado de forma atômica. Na tela, enquanto existe venda processando, uma camada de carregamento bloqueia a interface, então na prática o operador faz uma venda por vez.

**Comprovante como imagem.** O comprovante é um layout XML desenhado em um `Bitmap` com 384 px de largura (papel térmico de 58 mm). O mesmo bitmap aparece no modal e seria entregue ao SDK da impressora real.

**Impressão de todos os status.** O enunciado pede o comprovante com o status de cada transação, então imprimo também as rejeitadas e desfeitas. Se a impressão falhar, o erro é registrado no log e o resultado da venda não muda: a transação já foi concluída no backend e não faz sentido travar a tela por causa do papel. Nesse caso o modal mostra o botão "Reimprimir".

As impressões são feitas uma por vez (`Mutex`), porque uma impressora térmica atende um trabalho de cada vez e os comprovantes não podem se misturar. O comprovante tem margem no fim e o modal rola, para a imagem não ser cortada.

## Criptografia

O corpo do `POST /authorization` é o JSON da transação cifrado com AES-256-GCM, com IV de 12 bytes sorteado a cada mensagem e tag de 128 bits. O envio é o Base64 de `IV + texto cifrado + tag`, como `text/plain`, sobre HTTPS. O Base64 é feito na camada HTTP com `android.util.Base64`, porque o `java.util.Base64` exige API 26 e o minSdk é 24.

A chave está fixa no `PosConfig` só para a demonstração. Em produção ela viria de um canal seguro de provisionamento e ficaria no Android Keystore, nunca no código.

## Backend mockado

O `MockPaymentApi` decide o resultado pelos centavos do valor:

| Centavos | Resultado |
|----------|-----------|
| `,01` | Rejeitada |
| `,02` | Nunca resolve (testa o timeout de 15 s e o undo) |
| `,03` | Erro de comunicação (testa o undo) |
| qualquer outro | Aprovada após cerca de 2 s |

Exemplos: R$ 10,00 aprova, R$ 10,01 rejeita, R$ 10,02 estoura o tempo e é desfeita, R$ 10,03 falha na comunicação e é desfeita.

## Suposições

O enunciado não detalha alguns pontos, então assumi:

- O corpo cifrado é enviado em Base64 e a resposta do polling vem em JSON simples, sem criptografia.
- `paymentType` e `status` trafegam como texto, como no contrato (`Credito`/`Debito` e `APROVADA`/`REJEITADA`/`DESFEITA`).
- O campo `amount` não tem unidade definida no enunciado. Enviei o valor em centavos como inteiro.
- No polling, `204` ou `404` significa que a transação ainda está pendente. Qualquer outro código diferente de 200 é tratado como erro de comunicação.
- `merchantId` (15 dígitos) e `terminalId` (8 dígitos) vêm da configuração do terminal e são validados ao montar a requisição.

## Testes

Testes unitários na JVM, sem emulador:

```
./gradlew :app:testDebugUnitTest
```

| Classe | O que garante |
|--------|---------------|
| `SaleProcessorTest` | aprovada e rejeitada, ambas impressas; timeout de 15 s com `undo`; erro de comunicação com `undo` imediato; três tentativas de `undo` terminando em "falha ao desfazer"; falha de impressão sem mudar o resultado; cancelamento no meio da venda ainda envia o `undo` |
| `SaleRepositoryTest` | a venda termina e imprime sem nenhuma tela observando; o resultado fica pendente até o operador vê-lo; duas vendas em paralelo; reimpressão depois de uma falha |
| `SaleViewModelTest` | valor zerado gera erro; valor com máscara vira centavos |

Os testes usam `MockPaymentApi` com o relógio do `runTest`, então o timeout de 15 s roda em milissegundos de tempo virtual. Há uma impressora falsa e uma API que conta chamadas de `undo`.

Além disso, validei manualmente no aparelho os quatro cenários do mock (R$ 10,00, 10,01, 10,02 e 10,03), voltar durante uma venda, bloquear e desbloquear a tela, girar o aparelho e a reimpressão.

## Limitações conhecidas

- Voltar ou bloquear a tela não cancela mais a venda, mas se o sistema matar o processo do app no meio de uma venda, o `undo` não é enviado. O correto seria persistir as vendas pendentes e reenviar o `undo` na próxima abertura (por exemplo com `WorkManager`).
- A chave AES de demonstração está no código, como explicado acima.
- Não há persistência: o histórico de vendas some quando o app fecha.
