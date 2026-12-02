# Materiais de Divulgação e Portfólio — Modo Chuva

## 1. Descrição curta do repositório GitHub (até 350 caracteres)

> **Texto (278 caracteres):**  
> App Android nativo (Kotlin) para entregadores que usam GPS na chuva: bolha flutuante sobre o Waze/Maps com bloqueio total de toques acidentais, desbloqueio pelos botões físicos de volume (800 ms) e controle financeiro semanal + troca de óleo offline em SQLite.

---

## 2. Topics sugeridos para o GitHub

```text
android
kotlin
material3
sqlite
windowmanager
accessibility-service
foreground-service
delivery-app
mobile-development
portuguese
```

---

## 3. Post Técnico no LinkedIn (Android / Kotlin / Overlay / AccessibilityService)

```text
Como bloquear 100% dos toques da chuva na tela do Android sem esconder o Waze — e destravar pelos botões físicos de volume?

Esse foi o problema técnico que resolvi construindo o Modo Chuva (com.modochuva.app) em Kotlin (JVM 17, API 26–34, Material 3).

Na prática, a arquitetura gira em torno de três decisões no Android:

1. Overlay persistente com WindowManager e Foreground Service (specialUse)
O RainOverlayService mantém uma bolha flutuante arrastável usando TYPE_APPLICATION_OVERLAY. Ao tocar nela, o serviço sobe uma camada MATCH_PARENT transparente sem FLAG_NOT_TOUCHABLE e com FLAG_KEEP_SCREEN_ON. Assim, o OnTouchListener consome todos os toques acidentais da chuva enquanto o mapa continua visível e a tela não apaga.

2. Desbloqueio por hardware com AccessibilityService
Com a tela travada contra toques, o desbloqueio precisa acontecer fora da camada touch. Configurei o VolumeUnlockAccessibilityService com canRequestFilterKeyEvents="true" e flagRequestFilterKeyEvents para monitorar KEYCODE_VOLUME_UP e KEYCODE_VOLUME_DOWN em onKeyEvent. Se ambos forem acionados juntos ou em sequência dentro de uma janela de 800 ms, o serviço dispara o desbloqueio.

3. Comunicação interna segura (Android 13+)
O evento de desbloqueio envia um Intent com ACTION_UNLOCK_RAIN_MODE restrito ao pacote (setPackage), recebido no RainOverlayService por um BroadcastReceiver registrado com RECEIVER_NOT_EXPORTED.

Além do bloqueio, o app traz um painel em Material 3 com ViewBinding e SQLiteOpenHelper (modo_chuva.db) para registrar ganhos/gastos dos últimos 7 dias e histórico de troca de óleo 100% offline.

Código e documentação técnica no GitHub: [INSERIR LINK DO REPOSITÓRIO]

#AndroidDev #Kotlin #Android #MobileDevelopment #Material3 #SQLite #SoftwareEngineering
```

---

## 4. Post de Produto / Problema Real no LinkedIn

```text
Quem já trabalhou na rua fazendo entregas de moto na chuva conhece um problema clássico: os pingos d'água na tela começam a clicar em tudo no Waze ou no Google Maps.

A tela dá zoom sozinha, abre menus, sai da rota — e desligar a tela não é opção porque você precisa ver o mapa no trânsito.

Em vez de ficar só na teoria, transformei essa dor real da rotina de entregas em São Paulo em um aplicativo Android nativo em Kotlin: o Modo Chuva.

O que ele faz na prática:
- Mantém uma bolha flutuante ("CHUVA") sobre o Waze ou Google Maps;
- Com um toque, congela os toques na tela sem esconder o mapa e sem deixar a tela apagar;
- Para destravar (mesmo de luva ou com a tela molhada), basta apertar Volume - e Volume + juntos ou em sequência rápida;
- Ainda inclui controle offline de ganhos e gastos dos últimos 7 dias e anotações de troca de óleo salvos direto no aparelho em SQLite.

Para mim, construir software começa exatamente assim: observando um gargalo real da operação e desenhando uma solução simples, direta e confiável para quem está na ponta.

Se quiser conferir os detalhes técnicos e a arquitetura no GitHub: [INSERIR LINK DO REPOSITÓRIO]

#DesenvolvimentoMobile #Android #Kotlin #Produto #EngenhariaDeSoftware #LogisticaUrbana #Portfólio
```
