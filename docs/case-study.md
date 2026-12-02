# Estudo de Caso — Modo Chuva (`com.modochuva.app`)

## 1. Desafio

Na operação real de entregas urbanas em dias de chuva, motociclistas utilizam o smartphone preso ao guidão com aplicativos de navegação GPS (como Waze e Google Maps) abertos continuamente. Nesse cenário, pingos de água na tela capacitiva geram dezenas de toques acidentais por minuto — abrindo menus, movendo o mapa ou cancelando rotas em pleno trânsito.

Ao mesmo tempo, bloquear a tela pelo botão de energia inviabiliza a leitura do mapa, e soluções genéricas da loja muitas vezes exigem internet, exibem anúncios ou não oferecem um mecanismo confiável de desbloqueio quando a própria tela está coberta por uma camada de bloqueio. Além disso, o entregador precisa acompanhar o resultado líquido dos últimos 7 dias (ganhos menos gastos) e o controle de quilometragem da troca de óleo sem depender de conexão móvel.

---

## 2. Solução

Foi projetado e implementado um aplicativo Android nativo em **Kotlin (JVM 17)** com **Material 3**, **ViewBinding** e **SQLite** local, estruturado em quatro pilares:

1. **Overlay flutuante persistente (`RainOverlayService`):** um `ForegroundService` (`foregroundServiceType="specialUse"`) gerencia uma bolha arrastável (`"CHUVA"`) via `WindowManager` (`TYPE_APPLICATION_OVERLAY`), permitindo acionar o bloqueio a qualquer momento sobre o Waze ou Google Maps.
2. **Bloqueio total de toques sem apagar o mapa:** ao tocar na bolha, o serviço oculta o botão flutuante e exibe uma camada `MATCH_PARENT` transparente com borda indicativa. A ausência intencional de `FLAG_NOT_TOUCHABLE` faz com que a janela intercepte e consuma todos os eventos de toque (`setOnTouchListener { _, _ -> true }`), enquanto `FLAG_KEEP_SCREEN_ON` garante que o GPS permaneça aceso.
3. **Desbloqueio com 1 toque (`RainTileService` + Notificação):** após testes reais na chuva dentro de capa plástica na moto, o desbloqueio foi evoluído para `TileService` na Central de Controle do Android e botões de ação direta na notificação do `RainOverlayService` (`Destravar tela` / `Desativar`), removendo a dependência de `AccessibilityService` (`BIND_ACCESSIBILITY_SERVICE`) e facilitando a aprovação na Google Play Store.
4. **Painel operacional offline (`MainActivity` + `DatabaseHelper`):** persistência local em `modo_chuva.db` (`SQLiteOpenHelper`) com tabelas `finances` (cálculo automático dos últimos 7 dias) e `oil_changes` (registro de km atual, próxima troca, diferença restante e observação).

---

## 3. Decisões Técnicas

- **Foreground Service `specialUse` para Android 14 (API 34):** em vez de tentar manter janelas flutuantes sem serviço vinculado, o `RainOverlayService` declara `FOREGROUND_SERVICE_SPECIAL_USE` e `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` no `AndroidManifest.xml`, garantindo conformidade com as restrições modernas de execução em segundo plano.
- **Remoção de `AccessibilityService` após validação em campo:** no teste real sob chuva, pressionar botões físicos dentro da capa plástica e do suporte de guidão se mostrou pouco ergonômico, além de exigir permissão sensível na Play Store. A substituição por `RainTileService` + ações na notificação entrega desbloqueio imediato com 1 toque e reduz drasticamente a superfície de permissões.
- **SQLite nativo com `SQLiteOpenHelper`:** escolha proposital por zero dependências extras de ORM/rede para um banco enxuto de duas tabelas (`finances` e `oil_changes`), mantendo o APK leve e o funcionamento 100% offline.

---

## 4. Impacto para o Usuário

- **Navegação segura na chuva:** elimina toques fantasma sobre o Waze/Google Maps mantendo a visibilidade contínua da rota e a tela sempre ativa.
- **Desbloqueio prático com luvas ou tela molhada:** não depende de reconhecimento de toque na tela para sair do modo bloqueado — basta pressionar Volume - e Volume + em até 800 ms.
- **Visibilidade financeira e manutenção preventiva no mesmo app:** o entregador consulta o saldo líquido dos últimos 7 dias e quantos quilômetros faltam para a próxima troca de óleo em segundos, mesmo sem sinal de internet.
