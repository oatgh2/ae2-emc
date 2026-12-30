# AE2 EMC

Liga o EMC do [ProjectE](https://github.com/sinkillerj/ProjectE) ao [Applied Energistics 2](https://github.com/AppliedEnergistics/Applied-Energistics-2).

*Links ProjectE's EMC with Applied Energistics 2.*

**Minecraft 1.21.1 · NeoForge 21.1.224+ · AE2 19.2+ · ProjectE 1.1.0+ · JEI opcional**

## Blocos

| Bloco | O que faz |
|---|---|
| **Montador EMC** (EMC Assembler) | Fica ao lado de um Pattern Provider, como o Molecular Assembler. Executa Padrões EMC cobrando EMC de quem pediu o craft, do dono ou dos dois. Tem histórico do que gerou. |
| **Desmontador EMC** (EMC Disassembler) | Nó da rede ME. Com ele, o clique do meio num item do terminal abre a janela de quantidade com a aba **Queimar**, que transforma itens da rede em EMC. |
| **Leitor de EMC** (EMC Reader) | Nó da rede ME. Os terminais da rede mostram uma linha "EMC" só de leitura com o saldo do jogador, do dono ou dos dois. |

## Como usar

1. **Codificar:** no Terminal de Codificação de Padrões, a aba **Transmutação** lista os itens que você aprendeu no ProjectE e gera Padrões EMC.
2. **Pode usar EMC:** ligue o botão EMC ao codificar um padrão comum. Quando faltar um ingrediente na rede, o AE2 usa um Padrão EMC para gerá-lo.
3. **Crafting Plan:** mostra o custo em EMC por item e o total, e bloqueia o Start se faltar EMC.

## Compilar

```bash
./gradlew build            # jar em build/libs/
./gradlew runClient        # abre o jogo com o mod
./gradlew runGameTestServer
```

## Publicar uma versão

Crie e envie uma tag `vX.Y.Z`. O workflow `release.yml` compila, roda os testes, cria a release no GitHub e envia o jar para o CurseForge.

```bash
git tag v1.0.0 && git push origin v1.0.0
```

## Licença

[MIT](LICENSE)
