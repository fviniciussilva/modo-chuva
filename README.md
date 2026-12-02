# Modo Chuva (`com.modochuva.app`)

![Kotlin](https://img.shields.io/badge/Kotlin-JVM%2017-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-API%2026--34-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-1.12.0-0284C7?style=for-the-badge&logo=materialdesign&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-Local%20Offline-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.7%20%7C%20AGP%208.5.2-02303A?style=for-the-badge&logo=gradle&logoColor=white)

Aplicativo Android nativo desenvolvido em Kotlin para motociclistas e entregadores que utilizam apps de navegação GPS (como Waze e Google Maps) sob chuva, combinando bloqueio de toques acidentais na tela com controle financeiro semanal e registro de troca de óleo totalmente offline.

---

## O Problema

Quem trabalha com entregas urbanas sob chuva enfrenta dois gargalos recorrentes na operação diária:

1. **Toques fantasma na chuva sobre o GPS:** pingos d'água na tela capacitiva geram toques acidentais que fecham o trajeto, dão zoom involuntário ou pausam a navegação no Waze/Google Maps no meio do trânsito. Desligar a tela não é opção porque o entregador precisa visualizar o mapa continuamente.
2. **Controle operacional disperso e dependente de internet:** na rotina de rua, o entregador precisa registrar rapidamente ganhos, gastos (combustível, alimentação, manutenção) para enxergar o saldo líquido dos últimos 7 dias e acompanhar a quilometragem da troca de óleo sem depender de conexão ou planilhas pesadas.

---

## A Solução

O **Modo Chuva** resolve ambos os problemas em um fluxo direto e offline:

- **Botão flutuante `"CHUVA"` (`RainOverlayService`):** serviço em primeiro plano (`foregroundServiceType="specialUse"`) que exibe uma bolha flutuante arrastável sobre qualquer aplicativo via `WindowManager` (`TYPE_APPLICATION_OVERLAY` + `SYSTEM_ALERT_WINDOW`).
- **Camada de bloqueio transparente:** ao tocar na bolha, o serviço oculta o botão e adiciona uma camada `MATCH_PARENT` (`overlay_rain_lock.xml`) **sem** `FLAG_NOT_TOUCHABLE` e **com** `FLAG_KEEP_SCREEN_ON`, `FLAG_NOT_FOCUSABLE` e `FLAG_LAYOUT_IN_SCREEN`. Um `OnTouchListener` consome 100% dos eventos de toque (`{ _, _ -> true }`), mantendo o mapa visível e a tela acesa enquanto bloqueia os pingos de chuva.
- **Desbloqueio rápido com 1 toque (`RainTileService` + Notificação):**
  - **Central de Controle (Quick Settings Tile):** bloco **Modo Chuva** disponível na barra rápida do Android para travar ou destravar a tela com 1 único toque, mesmo usando luvas ou capa plástica.
  - **Botões direto na Notificação:** a notificação permanente do serviço oferece ações imediatas (**Destravar tela** / **Travar tela** e **Desativar**), sem precisar abrir configurações do sistema nem depender de `AccessibilityService`.
- **Painel Material 3 e persistência offline (`MainActivity` + `DatabaseHelper`):** tela única para checagem/ativação de permissões, acionamento do serviço flutuante, resumo financeiro automático dos últimos 7 dias (ganhos, gastos e líquido) e histórico de troca de óleo persistidos localmente em SQLite (`modo_chuva.db`).

---

## Arquitetura e Decisões Técnicas

| Componente / Camada | Implementação Real | Decisão Técnica e Motivo |
| :--- | :--- | :--- |
| **Overlay e Ciclo de Vida** | `RainOverlayService` (`foregroundServiceType="specialUse"`) | Garante sobrevivência do botão flutuante em segundo plano sobre o Waze/Maps com notificação discreta (`IMPORTANCE_LOW`), adequado ao requisito do Android 14 (API 34). |
| **Interceptação de Toques** | `WindowManager.LayoutParams` (`TYPE_APPLICATION_OVERLAY`) sem `FLAG_NOT_TOUCHABLE` e com `FLAG_KEEP_SCREEN_ON` | Sem `FLAG_NOT_TOUCHABLE`, o sistema entrega os eventos de toque ao overlay em vez do app abaixo; `FLAG_KEEP_SCREEN_ON` impede o desligamento da tela durante a navegação. |
| **Desbloqueio com 1 Toque** | `RainTileService` (`TileService`) + ações na Notificação | Permite travar/destravar pela Central de Controle ou pela notificação sem depender de `AccessibilityService` ou configurações do sistema. |
| **Comunicação Interna Segura** | `Intent(ACTION_UNLOCK_RAIN_MODE)` + `setPackage(packageName)` + `RECEIVER_NOT_EXPORTED` | Restringe o broadcast de desbloqueio ao próprio pacote da aplicação e atende às exigências de segurança do Android 13+ (API 33+). |
| **Persistência Local** | `DatabaseHelper` (`SQLiteOpenHelper`, banco `modo_chuva.db`, tabelas `finances` e `oil_changes`) | Armazenamento 100% offline, leve e sem dependências externas para cálculo de saldo dos últimos 7 dias e histórico de manutenção. |
| **Interface e Binding** | Material 3 (`Theme.Material3.DayNight.NoActionBar`) + `ViewBinding` | Reduz boilerplate de acesso a views com segurança de tipos e mantém interface limpa e legível em uso rápido. |

---

## Permissões e Porquê

| Permissão / Declaração | Onde é usada | Motivo no aplicativo |
| :--- | :--- | :--- |
| `SYSTEM_ALERT_WINDOW` | `RainOverlayService` / `MainActivity` | Exibir a bolha flutuante `"CHUVA"` e a camada transparente de bloqueio sobre outros aplicativos (Waze, Google Maps). |
| `FOREGROUND_SERVICE` e `FOREGROUND_SERVICE_SPECIAL_USE` | `RainOverlayService` | Manter o serviço de overlay ativo de forma contínua durante o trajeto sem ser encerrado pelo sistema (Android 14+). |
| `POST_NOTIFICATIONS` | `MainActivity` / `RainOverlayService` | Exibir a notificação obrigatória do Foreground Service no Android 13+ (API 33+) com botões de destravar e desativar. |

---

## Como Compilar

### Pré-requisitos
- JDK 17
- Android SDK com plataforma **API 34** instalada
- Gradle Wrapper incluído no projeto (**Gradle 8.7** / **AGP 8.5.2**)

### Build via linha de comando

```bash
./gradlew assembleDebug
```

No Windows (PowerShell/CMD):

```powershell
.\gradlew.bat assembleDebug
```

O APK de depuração será gerado em:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Instalação e Primeiro Uso
1. Instale o `app-debug.apk` no dispositivo Android (API 26+).
2. Abra o **Modo Chuva** e conceda a permissão **Permitir Sobrepor Apps** (habilita a bolha flutuante sobre o GPS).
3. Toque em **Ativar Bolinha**, abra o Waze ou Google Maps, toque em **CHUVA** para travar a tela e destrave com **1 toque** pela **Central de Controle** (bloco Modo Chuva) ou pelo botão **Destravar tela** na notificação.

---

## Demonstração Visual

> *Adicione os prints reais do dispositivo e um GIF demonstrando o fluxo sobre o Waze/Google Maps antes de publicar no portfólio.*

| Painel Principal (Material 3) | Bolha Flutuante sobre o GPS | Modo Chuva Ativo (Tela Travada) |
| :---: | :---: | :---: |
| ![Painel Principal](docs/assets/screenshot-main.png) | ![Bolha Flutuante](docs/assets/screenshot-bubble.png) | ![Modo Chuva Ativo](docs/assets/screenshot-lock.png) |

**GIF de demonstração:**

```markdown
![Demonstração Modo Chuva](docs/assets/demo-modo-chuva.gif)
```
