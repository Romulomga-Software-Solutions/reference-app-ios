#!/bin/sh
# Mutação nos arquivos mudados (dono, 27/11/2026). Manual, nunca num hook: roda no fim de uma feature, antes do pronto.
#
#   Scripts/mutation.sh                 os arquivos do escopo que mudaram desde o origin/develop (ou origin/main, origin/master)
#   Scripts/mutation.sh --base <ramo>   compara com outro ramo
#   Scripts/mutation.sh <arquivo>...    só esses arquivos (para reconferir um arquivo depois de um teste novo)
#   Scripts/mutation.sh --all           o escopo inteiro (algumas horas: só com o ok do dono, fora do CI)
#   Scripts/mutation.sh --yes           roda mesmo acima de 30 min estimados (só com o ok do dono)
#   Scripts/mutation.sh --workers 1     um simulador só (mais lento, mais estável)
#
# Escopo com meta: Domain/, os ViewModels e, em Data, os repositórios, os DTOs e as escritas do store
# (Store+<Assunto>). Meta: 80 % por arquivo mudado e nenhum sobrevivente num arquivo que já estava em 100 %
# (Scripts/mutation-perfect.txt). Equivalente só conta se estiver em Scripts/mutation-equivalents.tsv (cresce só com o
# ok do dono). Roda numa worktree em ~/Library/Caches/referenceapp-mutation, nunca no repositório de trabalho. Ferramenta: swift-mutation-testing v1.7.1 (compilado do código-fonte). Saída:
# 0 meta atingida, 1 abaixo da meta, 2 sem veredito (a ferramenta ou a cópia falhou, ou o simulador não falou com o
# teste mesmo depois de uma repetição: não é falta de teste), 3 a estimativa passa do orçamento.
exec python3 "$(dirname "$0")/mutation.py" "$@"
