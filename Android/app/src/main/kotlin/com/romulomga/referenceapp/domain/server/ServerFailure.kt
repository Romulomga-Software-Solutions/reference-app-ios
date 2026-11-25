package com.romulomga.referenceapp.domain.server

/**
 * O que deu errado ao ler o servidor, como as telas distinguem: sem conexão (a cópia na tela fica, "Tentar de novo"
 * quando a internet voltar) ou qualquer outra coisa do lado do servidor. Uma tela nunca vê uma `IOException` nem um
 * código HTTP. Mora aqui porque as telas e o `designsystem/` a veem; quem converte o erro da rede nela é `data/`
 * (`ServerFailures.map`, em `data/network/`).
 */
enum class ServerFailure {
    OFFLINE,
    SERVER
}
