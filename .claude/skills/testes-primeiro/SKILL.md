---
name: testes-primeiro
description: Escreve uma feature ou correção de ReferenceApp (iOS) com os testes antes do código, do jeito do dono - casos em linguagem natural aprovados pelo dono, testes que falham pelo motivo certo (escritos por um subagente que não vê a implementação), implementação sem mexer nesses testes e a mutação nos arquivos mudados. Use em toda tarefa que muda regra de domínio, ViewModel, repositório ou DTO; não use para layout puro, texto ou configuração.
---

# Testes primeiro (iOS)

O fluxo de toda mudança com regra (dono, 27/11/2026). As regras de teste do projeto estão em `.claude/rules/testes.md` e valem
inteiras aqui: teste que falha nunca é apagado, pulado nem afrouxado; os testes espelham as pastas do código.

## 1. Casos em linguagem natural (pare e espere o dono)

Liste o que vai ser testado, um caso por linha, em português e sem código: a situação, a ação e o que se espera ver.
Cubra o caminho feliz, os limites (vazio, um, o limite exato, o valor `0`, o texto só com espaços), a falha (erro do
servidor, sem rede), o cancelamento e, em ação que grava, envia, apaga ou abre, os dois toques. Diga em que arquivo
espelho cada caso vai morar (`App/Tests/` espelha `App/Sources/`: `<X>.swift` → `<X>Tests.swift` no mesmo caminho).

Exemplo: "com preço `"0"` em texto, o evento é gratuito"; "dois toques em Inscrever-se abrem o link uma vez só".

**Pare aqui.** Só siga com o ok do dono; ajuste a lista ao que ele disser. Os casos aprovados são a especificação: os
passos seguintes não acrescentam nem tiram caso sem perguntar.

## 2. Testes primeiro, num subagente (falham pelo motivo certo)

1. Crie só o esqueleto da API que os testes vão chamar: as assinaturas novas, com o corpo neutro (devolve vazio,
   `false`, `nil`; nunca o comportamento). É o mínimo para o teste compilar. No Swift, o corpo neutro é `return []`, `return false` ou `return nil`; `fatalError` não serve (vira crash, não asserção).
2. Dispare um subagente (`Agent`, `general-purpose`, **modelo `sonnet`**) com o prompt do quadro abaixo. Ele não vê a
   implementação: recebe os casos e as assinaturas, nunca o plano nem o corpo do código que vai mudar.
3. Rode só esses testes (`xcodebuild test -project App/ReferenceApp.xcodeproj -scheme ReferenceApp -destination 'platform=iOS Simulator,id=<UUID>' -only-testing:ReferenceAppTests/<Suíte>`) e confira **um por um** que falham **por asserção** (`#expect` com o valor
   esperado e o obtido), nunca por erro de compilação, crash ou dublê ausente. Mostre o trecho da saída na resposta.
4. Teste que não compila, que perde um caso aprovado ou que passa antes da implementação sem ser caso negativo: devolva
   ao subagente com o motivo. **Na segunda vez seguida**, refaça o passo com o modelo `opus`.
5. Caso negativo que passa antes da implementação está certo (dono, 28/11): contra o corpo neutro, o teste que diz
   "não acontece" (`false`, vazio, nulo) ou que descreve o que o código já faz não tem como falhar. Ele não volta ao
   subagente: liste esses testes na resposta, e quem prova que eles pegam erro é a mutação do passo 4.

```text
Responda e escreva o relatório em pt-BR. Você escreve testes de iOS para o ReferenceApp, antes do código existir.
Escreva SÓ os testes; não leia nem altere código de produção além das assinaturas abaixo.
Grave cada arquivo só pela ferramenta Write ou Edit, nunca por script (Python, sed, heredoc): os hooks do repositório
só veem essas duas, e a gravação por script escapa do lint.

Casos aprovados pelo dono (cada um vira um ou mais testes; não acrescente nem tire caso):
<os casos do passo 1, como foram aprovados>

Assinaturas disponíveis (o corpo ainda é neutro; teste o comportamento descrito nos casos, não o corpo):
<as assinaturas do esqueleto e dos tipos que os testes usam>

Onde escrever: <o arquivo espelho>. Leia antes as regras de teste em .claude/rules/testes.md e copie a forma dos testes vizinhos
na mesma pasta: `@Test func <frase do caso>() async`, `#expect`/`#require`. Dublês só à mão, os que já existem em `App/Tests/Mocks/` (crie um novo ali se faltar).
Cada asserção compara o valor inteiro esperado (o estado da tela, a lista inteira, o evento com os parâmetros), nunca
só "não é nulo" ou "não está vazio". Nomeie cada teste pela frase do caso.
No fim: a lista "caso -> teste(s)" e o que você não conseguiu cobrir, com o motivo.
```

## 3. Implementação, sem mexer nesses testes

Grave todo `.swift` só por `Write` ou `Edit`, nunca por script: os hooks de antes e depois de gravar só veem essas
duas ferramentas (dono, 28/11).

Implemente até os testes do passo 2 passarem. **Não altere nenhum deles**: nem a asserção, nem o valor esperado, nem o
nome, nem um `.disabled`/`@Ignore`. Se um teste parecer errado (contradiz um caso aprovado ou uma regra do projeto),
**pare** e diga ao dono qual teste, qual caso e por quê; só mude com o ok dele. Rode a suíte inteira (os comandos do `CLAUDE.md`) no
fim: nada que já passava pode quebrar.

## 4. Mutação nos arquivos mudados

Rode `Scripts/mutation.sh` nos arquivos mudados. No iOS ela demora (cerca de 3 min por mutante): rode no fim da feature; acima de 30 min estimados o script para, e só com o ok do dono vai o `--yes`. A ferramenta escolhe os testes pela cobertura, então a saída também lista o mutante morto por teste de outro arquivo: reforce o espelho nesses casos. Para cada sobrevivente da saída (arquivo, linha, mutação, o
teste espelho que devia pegar). Numa branch feita a partir de outra branch de trabalho, passe `--base <branch de
trabalho>` ou os arquivos: o padrão (`origin/develop`) traria a branch-mãe inteira (dono, 28/11).

- escreva o teste que falta ou deixe a asserção mais forte, no teste espelho, e rode o arquivo de novo
  (`Scripts/mutation.sh <arquivo>`);
- **nunca** mude o código de produção para o mutante sumir;
- se a mutação não muda nada que um teste consiga ver, é equivalente: proponha ao dono a linha do
  `Scripts/mutation-equivalents.tsv` com o motivo, e só a acrescente com o ok dele (o `settings.json` pergunta).

Saída `2` com "SEM VEREDITO" é o simulador que não falou com o teste, não falta de teste: não escreva teste por
ela; rode de novo mais tarde e, se repetir, diga ao dono. A tarefa só está pronta com a meta atingida (saída `0`), ou
com o dono dizendo que adia.

### Numa máquina nova

- **A ferramenta** (uma vez, ~3 min): `git clone --depth 1 --branch v1.7.1 https://github.com/ericodx/swift-mutation-testing.git /tmp/smt && (cd /tmp/smt && swift build -c release) && mkdir -p ~/.local/bin && cp /tmp/smt/.build/release/swift-mutation-testing ~/.local/bin/`.
  Sem ela, o `Scripts/mutation.sh` para e mostra este comando.
- **O resto o script faz:** a cópia de trabalho em `~/Library/Caches/referenceapp-mutation`, o simulador "ReferenceApp
  Mutation" (criado se faltar; um simulador já usado pesa gigabytes que cada clone copia), a conferência de disco (6 GB
  livres), o marcador que tira do Spotlight a cópia, os builds e os clones (indexá-los travou o Mac em 27/11) e a
  limpeza dos clones no fim.
- **A primeira rodada é fria** (~10 min só de build); as seguintes reaproveitam o build e o cache.
- **Um trabalho pesado por vez:** a mutação com um Gradle rodando ao lado travou o Mac (27/11).

## 5. Fim

Conte ao dono: os casos e os testes que os cobrem, a nota da mutação por arquivo e o que ficou equivalente. Se a
mudança vale também para o Android (`~/Desktop/reference-app-android`), entregue o "Prompt para o gêmeo" (regra global) com **os casos aprovados no passo 1,
como foram aprovados**: a outra plataforma usa esta skill a partir do passo 2, sem perguntar os casos de novo.
