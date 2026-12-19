# Veinminer Lite (Fabric, Minecraft 26.3)

Quebra veios de minério e troncos inteiros de uma vez. Código novo, só depende de **Fabric Loader + Fabric API**.
Só precisa estar instalado no **servidor** (em mundo local, no próprio jogo). Quem entra sem o mod no cliente funciona normalmente.

## Uso
- Agache (shift) e quebre um minério com picareta, ou um tronco com machado: o veio inteiro quebra.
- `/veinminer toggle` liga/desliga só para você. `/veinminer status` mostra o estado.

## Configuração (`config/veinminerlite.json`, criada na 1ª execução; recarrega sozinha ao salvar)
| Opção | Padrão | O que faz |
|---|---|---|
| `enabled` | true | liga/desliga no servidor |
| `require_sneak` | true | exige agachar |
| `max_blocks` | 64 | máximo de blocos extras por veio |
| `max_distance` | 16 | distância máxima do bloco inicial |
| `diagonal` | true | considera vizinhos diagonais |
| `connect_variants` | true | minério normal e deepslate contam como o mesmo veio |
| `consume_durability` | true | gasta durabilidade da ferramenta |
| `stop_before_tool_breaks` | true | para antes de a ferramenta quebrar |
| `require_correct_tool` | true | só quebra blocos que a ferramenta colhe corretamente |
| `allow_in_creative` | false | funciona no criativo |
| `groups` | picareta→minérios, machado→troncos | lista de `{tools, blocks}`; aceita `"minecraft:id"` ou `"#namespace:tag"` |

## Compilar
Requisitos: **JDK 25**.
```
gradle wrapper --gradle-version 9.6.0     # gera gradlew (uma vez; ou copie o gradlew do fabric-example-mod)
./gradlew build
```
O jar fica em `build/libs/veinminer-lite-1.0.0+mc26.3.jar` (use o que NÃO termina em `-sources`).

O `fabric.mod.json` exige exatamente `"minecraft": "26.3"`.
